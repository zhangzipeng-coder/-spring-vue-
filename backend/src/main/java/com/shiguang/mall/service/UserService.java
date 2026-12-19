package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.shiguang.mall.common.BizException;
import com.shiguang.mall.common.JsonUtils;
import com.shiguang.mall.dto.Dtos;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.ProductCategoryMapper;
import com.shiguang.mall.mapper.UserAddressMapper;
import com.shiguang.mall.mapper.UserMapper;
import com.shiguang.mall.mapper.UserPreferenceMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class UserService {
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^1[3-9]\\d{9}$");

    private final UserMapper userMapper;
    private final UserPreferenceMapper preferenceMapper;
    private final UserAddressMapper addressMapper;
    private final ProductCategoryMapper categoryMapper;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserMapper userMapper, UserPreferenceMapper preferenceMapper, UserAddressMapper addressMapper,
                       ProductCategoryMapper categoryMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.preferenceMapper = preferenceMapper;
        this.addressMapper = addressMapper;
        this.categoryMapper = categoryMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public Map<String, Object> me(Long userId) {
        Entities.User user = userMapper.selectById(userId);
        if (user == null) throw BizException.notFound("用户不存在");
        return profileView(user);
    }

    @Transactional
    public Map<String, Object> updateMe(Long userId, Dtos.UpdateProfileReq req) {
        if (req.nickname() == null && req.avatarUrl() == null && req.email() == null && req.phone() == null) {
            throw BizException.validation("至少需要修改一项资料");
        }
        Entities.User user = userMapper.selectById(userId);
        if (user == null) throw BizException.notFound("用户不存在");
        if (req.nickname() != null) {
            String nickname = req.nickname().trim();
            if (nickname.length() < 2 || nickname.length() > 20) throw BizException.validation("昵称长度需为 2-20 个字符");
            user.setNickname(nickname);
        }
        if (req.avatarUrl() != null) {
            String avatar = req.avatarUrl().trim();
            if (!avatar.isEmpty() && !avatar.startsWith("/uploads/") && !avatar.startsWith("https://") && !avatar.startsWith("http://")) {
                throw BizException.validation("头像地址不合法");
            }
            user.setAvatarUrl(avatar.isEmpty() ? null : avatar);
        }
        if (req.email() != null) {
            String email = req.email().trim();
            if (!email.isEmpty() && !EMAIL.matcher(email).matches()) throw BizException.validation("邮箱格式不正确");
            user.setEmail(email.isEmpty() ? null : email);
        }
        if (req.phone() != null) {
            String phone = req.phone().trim();
            if (!phone.isEmpty() && !PHONE.matcher(phone).matches()) throw BizException.validation("手机号格式不正确");
            user.setPhone(phone.isEmpty() ? null : phone);
        }
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
        return profileView(user);
    }

    @Transactional
    public void changePassword(Long userId, Dtos.ChangePasswordReq req) {
        Entities.User user = userMapper.selectById(userId);
        if (user == null) throw BizException.notFound("用户不存在");
        if (!passwordEncoder.matches(req.oldPassword(), user.getPasswordHash())) {
            throw BizException.badRequest("AUTH_OLD_PASSWORD_WRONG", "旧密码不正确");
        }
        if (req.oldPassword().equals(req.newPassword()) || passwordEncoder.matches(req.newPassword(), user.getPasswordHash())) {
            throw BizException.validation("新密码不能与旧密码相同");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user.setTokenVersion((user.getTokenVersion() == null ? 0 : user.getTokenVersion()) + 1);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
    }

    private Map<String, Object> profileView(Entities.User user) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("username", user.getUsername());
        map.put("nickname", user.getNickname());
        map.put("avatarUrl", user.getAvatarUrl());
        map.put("phone", user.getPhone());
        map.put("email", user.getEmail());
        map.put("role", user.getRole());
        map.put("status", user.getStatus());
        map.put("lastLoginAt", user.getLastLoginAt());
        map.put("createdAt", user.getCreatedAt());
        return map;
    }

    public Map<String, Object> getPreferences(Long userId) {
        Entities.UserPreference pref = preferenceMapper.selectById(userId);
        Map<String, Object> result = new LinkedHashMap<>();
        if (pref == null) {
            result.put("categoryIds", List.of());
            result.put("minPrice", null);
            result.put("maxPrice", null);
            result.put("tags", List.of());
            return result;
        }
        List<Long> rawIds = JsonUtils.parse(pref.getCategoryIds(), new TypeReference<List<Long>>() {});
        List<Long> validIds = new ArrayList<>();
        if (rawIds != null && !rawIds.isEmpty()) {
            List<Entities.ProductCategory> enabled = categoryMapper.selectList(Wrappers.<Entities.ProductCategory>lambdaQuery()
                    .in(Entities.ProductCategory::getId, rawIds)
                    .eq(Entities.ProductCategory::getLevel, 2)
                    .eq(Entities.ProductCategory::getStatus, "ENABLED")
                    .isNull(Entities.ProductCategory::getDeletedAt));
            Set<Long> enabledIds = new HashSet<>();
            enabled.forEach(c -> enabledIds.add(c.getId()));
            for (Long id : rawIds) {
                if (enabledIds.contains(id)) validIds.add(id);
            }
        }
        result.put("categoryIds", validIds);
        result.put("minPrice", pref.getMinPrice());
        result.put("maxPrice", pref.getMaxPrice());
        List<String> tags = JsonUtils.parse(pref.getTags(), new TypeReference<List<String>>() {});
        result.put("tags", tags == null ? List.of() : tags);
        return result;
    }

    @Transactional
    public Map<String, Object> savePreferences(Long userId, Dtos.PreferenceReq req) {
        List<Long> rawIds = req.categoryIds() == null ? List.of() : req.categoryIds();
        LinkedHashSet<Long> ids = new LinkedHashSet<>(rawIds);
        if (ids.size() > 5) throw BizException.validation("最多选择 5 个偏好分类");
        if (ids.size() != rawIds.stream().distinct().count()) throw BizException.validation("偏好分类不能重复");
        for (Long id : ids) {
            if (id == null) throw BizException.validation("偏好分类不合法");
            Entities.ProductCategory cat = categoryMapper.selectById(id);
            if (cat == null || cat.getDeletedAt() != null || cat.getLevel() != 2 || !"ENABLED".equals(cat.getStatus())) {
                throw BizException.validation("偏好分类必须是启用的二级分类");
            }
        }
        BigDecimal min = req.minPrice();
        BigDecimal max = req.maxPrice();
        if (min != null && min.signum() < 0 || max != null && max.signum() < 0) throw BizException.validation("预算不能小于 0");
        if (min != null && max != null && min.compareTo(max) > 0) throw BizException.validation("预算下限不能大于上限");
        List<String> rawTags = req.tags() == null ? List.of() : req.tags();
        LinkedHashSet<String> tags = new LinkedHashSet<>();
        for (String t : rawTags) {
            if (t == null) throw BizException.validation("偏好标签不合法");
            String tag = t.trim();
            if (tag.isEmpty() || tag.length() > 20) throw BizException.validation("偏好标签长度需为 1-20 个字符");
            tags.add(tag);
        }
        if (tags.size() > 10) throw BizException.validation("最多选择 10 个偏好标签");
        LocalDateTime now = LocalDateTime.now();
        Entities.UserPreference pref = preferenceMapper.selectById(userId);
        boolean insert = pref == null;
        if (insert) {
            pref = new Entities.UserPreference();
            pref.setUserId(userId);
            pref.setCreatedAt(now);
        }
        pref.setCategoryIds(JsonUtils.toJson(new ArrayList<>(ids)));
        pref.setMinPrice(min);
        pref.setMaxPrice(max);
        pref.setTags(JsonUtils.toJson(new ArrayList<>(tags)));
        pref.setUpdatedAt(now);
        if (insert) preferenceMapper.insert(pref); else preferenceMapper.updateById(pref);
        return getPreferences(userId);
    }

    public List<Map<String, Object>> listAddresses(Long userId) {
        List<Entities.UserAddress> list = addressMapper.selectList(Wrappers.<Entities.UserAddress>lambdaQuery()
                .eq(Entities.UserAddress::getUserId, userId)
                .orderByDesc(Entities.UserAddress::getIsDefault)
                .orderByDesc(Entities.UserAddress::getUpdatedAt)
                .orderByDesc(Entities.UserAddress::getId));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Entities.UserAddress a : list) result.add(addressView(a));
        return result;
    }

    @Transactional
    public Map<String, Object> addAddress(Long userId, Dtos.AddressReq req) {
        Long count = addressMapper.selectCount(Wrappers.<Entities.UserAddress>lambdaQuery().eq(Entities.UserAddress::getUserId, userId));
        if (count != null && count >= 20) throw BizException.conflict("ADDRESS_LIMIT_EXCEEDED", "收货地址最多保存 20 条");
        boolean makeDefault = (count == null || count == 0) || Boolean.TRUE.equals(req.isDefault());
        if (makeDefault) clearDefault(userId);
        LocalDateTime now = LocalDateTime.now();
        Entities.UserAddress address = new Entities.UserAddress();
        address.setUserId(userId);
        fillAddress(address, req);
        address.setIsDefault(makeDefault ? 1 : 0);
        address.setCreatedAt(now);
        address.setUpdatedAt(now);
        addressMapper.insert(address);
        return addressView(address);
    }

    @Transactional
    public Map<String, Object> updateAddress(Long userId, Long id, Dtos.AddressReq req) {
        Entities.UserAddress address = ownAddress(userId, id);
        boolean makeDefault = Boolean.TRUE.equals(req.isDefault());
        if (makeDefault) clearDefault(userId);
        fillAddress(address, req);
        address.setIsDefault(makeDefault ? 1 : 0);
        address.setUpdatedAt(LocalDateTime.now());
        addressMapper.updateById(address);
        return addressView(address);
    }

    @Transactional
    public void deleteAddress(Long userId, Long id) {
        Entities.UserAddress address = ownAddress(userId, id);
        addressMapper.deleteById(id);
        if (Integer.valueOf(1).equals(address.getIsDefault())) {
            List<Entities.UserAddress> rest = addressMapper.selectList(Wrappers.<Entities.UserAddress>lambdaQuery()
                    .eq(Entities.UserAddress::getUserId, userId)
                    .orderByDesc(Entities.UserAddress::getUpdatedAt)
                    .orderByDesc(Entities.UserAddress::getId)
                    .last("LIMIT 1"));
            if (!rest.isEmpty()) {
                Entities.UserAddress next = rest.get(0);
                next.setIsDefault(1);
                next.setUpdatedAt(LocalDateTime.now());
                addressMapper.updateById(next);
            }
        }
    }

    @Transactional
    public Map<String, Object> setDefaultAddress(Long userId, Long id) {
        Entities.UserAddress address = ownAddress(userId, id);
        clearDefault(userId);
        address.setIsDefault(1);
        address.setUpdatedAt(LocalDateTime.now());
        addressMapper.updateById(address);
        return addressView(address);
    }

    private Entities.UserAddress ownAddress(Long userId, Long id) {
        Entities.UserAddress address = addressMapper.selectOne(Wrappers.<Entities.UserAddress>lambdaQuery()
                .eq(Entities.UserAddress::getId, id).eq(Entities.UserAddress::getUserId, userId));
        if (address == null) throw BizException.notFound("收货地址不存在");
        return address;
    }

    private void clearDefault(Long userId) {
        Entities.UserAddress reset = new Entities.UserAddress();
        reset.setIsDefault(0);
        addressMapper.update(reset, Wrappers.<Entities.UserAddress>lambdaUpdate().eq(Entities.UserAddress::getUserId, userId));
    }

    private void fillAddress(Entities.UserAddress address, Dtos.AddressReq req) {
        address.setReceiverName(req.receiverName().trim());
        address.setPhone(req.phone().trim());
        address.setProvince(req.province().trim());
        address.setCity(req.city().trim());
        address.setDistrict(req.district().trim());
        address.setDetailAddress(req.detailAddress().trim());
    }

    public Map<String, Object> addressView(Entities.UserAddress a) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", a.getId());
        map.put("receiverName", a.getReceiverName());
        map.put("phone", a.getPhone());
        map.put("province", a.getProvince());
        map.put("city", a.getCity());
        map.put("district", a.getDistrict());
        map.put("detailAddress", a.getDetailAddress());
        map.put("isDefault", Integer.valueOf(1).equals(a.getIsDefault()));
        return map;
    }
}
