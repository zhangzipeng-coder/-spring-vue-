package com.shiguang.mall.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.shiguang.mall.common.JsonUtils;
import com.shiguang.mall.config.AiProperties;
import com.shiguang.mall.entity.Entities;
import com.shiguang.mall.mapper.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 演示数据初始化（附录 B）：所有时间以执行时刻为基准生成，事务内完成，失败自动回滚。
 * 仅在 sys_user 为空时执行；重建演示数据可通过 database/reset_demo.sql 重置后重启，
 * 或设置环境变量 DEMO_RESET=true（仅演示环境，启动时清空全部表并重新生成）。
 * 新生成演示数据后会在应用就绪阶段自动异步触发 REC_STAT / REC_SIMILARITY / REC_PROFILE_FULL / REC_EVAL。
 */
@Component
@Order(10)
public class DemoDataInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);
    private static final String[] USER_NICKNAMES = {"小满同学", "山茶", "阿梨", "青柠", "北岛", "南栀", "木棉", "星河", "清欢", "一苇", "半夏", "松果",
            "云朵", "听风", "栗子", "南风", "小鹿", "远山", "拾月", "朝颜", "麦子", "溪桥", "知夏", "晚舟", "阿柚", "竹影", "星河湾", "梨涡",
            "小禾", "白露", "青禾", "知秋"};

    private static final String[] CATEGORY_NAMES = {"数码", "家居生活", "食品饮料", "服饰鞋包", "美妆个护", "运动户外", "图书文创", "母婴玩具"};
    private static final String[][] CHILD_CATEGORIES = {
            {"耳机音箱", "键鼠外设", "智能穿戴"},
            {"水杯餐具", "灯具照明", "收纳床品"},
            {"茗茶冲饮", "休闲零食"},
            {"箱包配饰", "鞋靴运动"},
            {"护肤彩妆"},
            {"健身器材"},
            {"图书阅读", "文具手账"},
            {"益智玩具", "婴童用品"}
    };
    private static final String[][] CHILD_IMAGES = {
            {"headphone", "speaker"}, {"keyboard", "mouse"}, {"watch"},
            {"cup", "bottle"}, {"lamp"}, {"storage", "blanket"},
            {"tea"}, {"snack"},
            {"bag"}, {"shoe"},
            {"skincare"},
            {"dumbbell"},
            {"book"}, {"storage", "book"},
            {"toy"},
            {"blanket", "toy"}
    };

    /** 每个二级分类 4 个商品：名称|售价|原价|品牌|副标题|标签(逗号)|描述 */
    private static final String[][] PRODUCT_DATA = {
            {
                    "云感主动降噪蓝牙耳机|299|399|声屿|40小时续航，通勤更安静|降噪,蓝牙,长续航|采用混合主动降噪方案，支持通透模式与双设备连接，耳罩使用柔软蛋白皮，适合通勤与长时间办公佩戴。",
                    "轻巧入耳式无线耳机|129|169|声屿|单耳轻盈，连接稳定|蓝牙,入耳式,便携|单耳约 4 克，入耳贴合稳固，充电盒小巧便携，支持触控操作与日常防水。",
                    "木纹复古桌面音箱|219|269|木音|温润木纹，饱满声场|音箱,桌面,复古|复古木纹箱体搭配双单元扬声器，声音温暖自然，适合书桌与床头摆放。",
                    "便携防水蓝牙音箱|159|199|木音|IPX6 防水，户外随行|防水,便携,户外|支持 IPX6 级防水与 12 小时续航，挂绳设计方便户外露营与浴室使用。"
            },
            {
                    "客制化机械键盘 87键|329|399|键语|热插拔轴体，三模连接|机械键盘,热插拔,办公|87 键紧凑布局，支持蓝牙、有线与 2.4G 三模连接，轴体可热插拔更换，键帽为 PBT 材质。",
                    "静音无线鼠标|89|119|键语|人体工学，静音微动|鼠标,静音,无线|静音微动按键，握持曲线贴合手掌，一节电池可用约 12 个月。",
                    "无线轻薄键盘|139|169|简键|剪刀脚结构，安静输入|键盘,轻薄,无线|剪刀脚结构键程舒适，输入安静，机身轻薄便于随身携带。",
                    "人体工学垂直鼠标|109|139|简键|自然握姿，缓解手腕压力|鼠标,人体工学,办公|57 度垂直握姿设计，减少手腕扭转，适合长时间办公使用。"
            },
            {
                    "轻量运动智能手表|399|499|时刻|血氧监测，两周续航|智能手表,运动,健康|支持心率、血氧与睡眠监测，内置多种运动模式，典型使用场景续航约 14 天。",
                    "简约石英腕表|239|299|时刻|极简表盘，日常百搭|腕表,石英,简约|极简无刻度表盘，矿物强化玻璃镜面，表带柔软贴合，适合日常通勤搭配。",
                    "磁吸快充运动手环|169|219|轻动|睡眠监测，多运动模式|手环,运动,监测|大屏手环，支持睡眠与心率监测，磁吸充电更方便。",
                    "复古方形电子表|99|129|轻动|轻巧复古，夜光显示|电子表,复古,轻巧|复古方形表壳，轻巧树脂表带，支持夜光与日常防水。"
            },
            {
                    "轻量钛合金保温杯 450ml|129|159|暖屿|长效保温，便携防漏|保温杯,钛合金,便携|食品级钛合金内胆，轻量便携，旋盖密封防漏，适合办公与通勤。",
                    "玻璃花茶随行杯|69|89|暖屿|高硼硅玻璃，茶水分离|玻璃杯,随行,花茶|高硼硅玻璃杯身，自带茶水分离滤网，透明杯体方便观察茶汤。",
                    "陶瓷釉下彩马克杯|39|59|陶趣|手绘釉色，温润手感|陶瓷,马克杯,居家|釉下彩工艺，杯口圆润，适合日常饮水与办公室使用。",
                    "不锈钢焖烧罐|119|149|陶趣|长效锁温，焖粥带饭|焖烧罐,保温,带饭|双层抽真空结构，广口设计易清洗，可焖粥与携带汤品。"
            },
            {
                    "护眼全光谱台灯|199|259|拾光|国AA级照度，无频闪|台灯,护眼,学习|全光谱灯珠，光线柔和均匀，支持多档亮度调节，适合阅读与学习。",
                    "磁吸阅读小夜灯|59|79|拾光|三档色温，磁吸安装|夜灯,阅读,磁吸|磁吸底座可多角度调节，三档色温，低亮度不刺眼，适合床头阅读。",
                    "原木日落氛围灯|109|139|木光|柔和光晕，卧室氛围|氛围灯,原木,卧室|原木灯座搭配柔和灯罩，营造温暖氛围，适合卧室与客厅。",
                    "便携露营灯|89|119|野趣|多档调光，超长续航|露营灯,便携,户外|多档调光与暖光模式，挂扣设计，长续航适合露营与应急照明。"
            },
            {
                    "可折叠抽屉收纳箱|79|99|有序|透明可视，叠加稳固|收纳箱,折叠,家居|透明箱体一目了然，可折叠收纳，叠加使用节省空间。",
                    "软糯针织空调毯|139|179|眠物|亲肤透气，四季可用|毛毯,针织,亲肤|细腻针织面料，轻盈透气，适合空调房午睡与沙发盖毯。",
                    "真空压缩收纳袋套装|49|69|有序|大容量，防潮防尘|收纳袋,真空,旅行|多尺寸组合，手动抽气即可压缩，换季收纳与旅行都适用。",
                    "水洗棉四件套|299|369|眠物|柔软水洗棉，简约纯色|四件套,水洗棉,床品|水洗棉面料柔软亲肤，简约纯色设计，包含被套、床单与枕套。"
            },
            {
                    "明前龙井绿茶 100g|98|128|山露|清香鲜爽，春季新茶|绿茶,龙井,茶叶|明前采摘嫩芽，清香持久，汤色清亮，适合日常冲泡。",
                    "桂圆红枣枸杞茶|49|69|山露|独立小袋，温润甘甜|养生茶,红枣,独立装|桂圆、红枣与枸杞搭配，独立小袋包装，热水冲泡即可。",
                    "冷萃冻干咖啡 12颗|79|99|醒木|低温冻干，冷热即溶|咖啡,冻干,冷萃|低温冻干锁住香气，冷热水均可快速溶解，独立小罐便于携带。",
                    "白桃乌龙茶包 20袋|59|79|醒木|三角茶包，清甜果香|乌龙茶,白桃,茶包|三角立体茶包，乌龙茶底搭配白桃香气，冷泡热泡皆宜。"
            },
            {
                    "每日坚果混合装 30袋|89|119|果核|多种坚果，独立锁鲜|坚果,每日装,零食|多种坚果与果干科学配比，独立小袋锁鲜，方便随身补充能量。",
                    "海盐苏打饼干|29|39|麦田|酥脆低糖，海盐风味|饼干,苏打,海盐|薄脆苏打饼干，淡淡海盐风味，适合下午茶与办公室小食。",
                    "冻干草莓脆|39|49|果核|整颗冻干，酸甜酥脆|草莓,冻干,果干|整颗草莓低温冻干，保留果香与酥脆口感，不添加人工色素。",
                    "黑芝麻核桃丸|59|79|麦田|醇香不腻，便携小袋|芝麻丸,核桃,零食|黑芝麻与核桃仁细磨成丸，醇香不腻，独立包装方便携带。"
            },
            {
                    "轻便通勤双肩包|169|219|行简|防泼水面料，分区收纳|双肩包,通勤,防泼水|防泼水织物面料，独立电脑仓与多个收纳分区，适合日常通勤。",
                    "复古帆布托特包|119|149|行简|加厚帆布，大容量|托特包,帆布,大容量|加厚帆布材质，大容量主袋，可手提或单肩背负。",
                    "真皮极简卡包|89|119|行简|头层牛皮，轻薄多卡位|卡包,真皮,轻薄|头层牛皮制作，轻薄多卡位，可放常用银行卡与证件。",
                    "折叠旅行收纳包|99|129|行简|可折叠，干湿分离|旅行包,折叠,收纳|可折叠收纳，干湿分离设计，适合短途旅行与健身使用。"
            },
            {
                    "轻弹透气跑步鞋|299|399|逐风|回弹中底，透气网面|跑步鞋,透气,回弹|轻弹中底提供稳定缓震，透气工程网面保持足部干爽。",
                    "复古德训休闲鞋|259|329|逐风|柔软牛皮，百搭鞋型|休闲鞋,复古,百搭|柔软牛皮质感，经典德训鞋型，日常通勤与休闲都百搭。",
                    "居家软底拖鞋|49|69|逐风|轻盈软弹，防滑鞋底|拖鞋,居家,防滑|EVA 软底轻盈回弹，防滑纹路鞋底，适合居家与浴室穿着。",
                    "防泼水徒步鞋|399|499|逐风|抓地耐磨，防泼水鞋面|徒步鞋,防泼水,耐磨|防泼水鞋面与耐磨橡胶大底，抓地稳定，适合轻户外徒步。"
            },
            {
                    "氨基酸温和洁面乳|69|89|素研|细腻泡沫，温和清洁|洁面,氨基酸,温和|氨基酸表活配方，泡沫细腻易冲洗，清洁后不紧绷。",
                    "玻尿酸保湿精华液|159|199|素研|多重保湿，清爽不黏|精华,玻尿酸,保湿|多重玻尿酸复配，质地清爽易吸收，适合日常保湿护理。",
                    "清透防晒乳 SPF50+|109|139|素研|轻薄成膜，日常通勤|防晒,清透,通勤|SPF50+ PA++++ 防护，轻薄成膜，适合日常通勤使用。",
                    "丝绒雾面口红|99|129|素研|柔雾质地，显色持久|口红,雾面,彩妆|丝绒雾面质地，顺滑易涂抹，显色自然持久。"
            },
            {
                    "可调节环保哑铃|199|259|力场|包胶防滑，多档调节|哑铃,可调节,家用|环保包胶外层，多档重量调节，适合居家力量训练。",
                    "高弹防滑瑜伽垫|89|119|力场|加厚缓冲，防滑纹理|瑜伽垫,防滑,加厚|加厚 TPE 材质，双面防滑纹理，缓冲膝盖压力。",
                    "智能计数跳绳|59|79|力场|无绳有绳双模式，精准计数|跳绳,计数,健身|支持有绳与无绳双模式，屏幕实时计数，适合室内锻炼。",
                    "弹力阻力带套装|49|69|力场|五档阻力，便携收纳|阻力带,弹力,训练|五档阻力等级，天然乳胶材质，附收纳袋方便携带。"
            },
            {
                    "人间草木散文精选|45|58|墨页|细腻文字，记录四季日常|散文,文学,精装|精选四季草木与日常随笔，文字细腻温暖，精装小开本便于随身阅读。",
                    "轻松读懂经济学|59|78|墨页|生活案例，通俗易懂|经济,通识,入门|用生活案例讲解经济学基础概念，通俗易懂，适合零基础读者。",
                    "儿童自然观察绘本|68|88|墨页|手绘插图，亲子共读|绘本,自然,亲子|手绘风格插图搭配自然观察故事，适合亲子共读与启蒙。",
                    "时间管理实践手册|52|68|墨页|方法清晰，即学即用|成长,效率,实用|从目标拆解到日常复盘，提供清晰可执行的时间管理方法。"
            },
            {
                    "莫兰迪色中性笔 6支|29|39|纸间|顺滑速干，低饱和配色|中性笔,速干,手账|0.5mm 顺滑笔芯，速干墨水，低饱和莫兰迪色系适合手账记录。",
                    "复古牛皮手账本|49|65|纸间|可平摊装订，纸质细腻|手账本,复古,牛皮|复古牛皮封面，180 度平摊装订，内页纸质细腻适合钢笔书写。",
                    "桌面多功能笔筒|39|55|纸间|多格分区，原木质感|笔筒,桌面,收纳|多格分区设计，原木质感，可收纳笔具与便签小物。",
                    "和纸胶带组合装|25|35|纸间|多款图案，易撕不留胶|胶带,手账,组合|多款清新图案和纸胶带，易撕不留胶，适合手账装饰。"
            },
            {
                    "大颗粒益智积木|129|169|童创|圆润无毛刺，多场景拼搭|积木,益智,拼搭|大颗粒圆角设计，边角圆润无毛刺，适合亲子拼搭与启蒙。",
                    "儿童磁力片套装|159|199|童创|强磁吸附，色彩柔和|磁力片,益智,亲子|强磁吸附，色彩柔和，可拼搭多种立体造型，锻炼空间想象。",
                    "木质拼图动物乐园|69|89|童创|榉木材质，图案童趣|拼图,木质,早教|榉木材质打磨光滑，动物乐园图案童趣生动，适合早教认知。",
                    "迷你遥控小汽车|99|129|童创|耐摔机身，操作简单|玩具车,遥控,耐摔|迷你车身耐摔抗撞，遥控操作简单，适合室内玩耍。"
            },
            {
                    "婴儿纯棉纱布浴巾|79|99|幼芽|多层纱布，柔软吸水|浴巾,纱布,纯棉|多层纯棉纱布，柔软透气吸水快，适合婴儿沐浴与日常包裹。",
                    "儿童吸管保温杯|89|119|幼芽|食品级内胆，防漏吸管|儿童杯,保温,防漏|食品级不锈钢内胆，防漏吸管设计，方便儿童外出饮水。",
                    "宝宝硅胶围兜|39|55|幼芽|可折叠，易清洗|围兜,硅胶,易清洗|食品级硅胶材质，柔软可折叠，接食槽设计方便清洗。",
                    "婴儿安抚毛绒玩偶|69|89|幼芽|短绒面料，亲肤柔软|玩偶,安抚,毛绒|短绒面料亲肤柔软，造型圆润可爱，适合婴儿安抚陪伴。"
            }
    };

    private final UserMapper userMapper;
    private final UserPreferenceMapper preferenceMapper;
    private final UserAddressMapper addressMapper;
    private final ProductCategoryMapper categoryMapper;
    private final ProductMapper productMapper;
    private final TradeOrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderStatusLogMapper logMapper;
    private final ReviewMapper reviewMapper;
    private final UserBehaviorMapper behaviorMapper;
    private final RecExposureMapper exposureMapper;
    private final KbDocumentMapper docMapper;
    private final KbDocumentVersionMapper versionMapper;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate tx;
    private final AiProperties aiProperties;
    private final AttributionService attributionService;
    private final DataSource dataSource;
    private final RecJobService recJobService;

    @Value("${app.demo.enabled:true}")
    private boolean demoEnabled;
    @Value("${app.demo.reset:false}")
    private boolean demoReset;
    @Value("${app.admin.init-password:Admin@123456}")
    private String adminInitPassword;
    private volatile boolean seededThisRun = false;

    public DemoDataInitializer(UserMapper userMapper, UserPreferenceMapper preferenceMapper, UserAddressMapper addressMapper,
                               ProductCategoryMapper categoryMapper, ProductMapper productMapper, TradeOrderMapper orderMapper,
                               OrderItemMapper orderItemMapper, OrderStatusLogMapper logMapper, ReviewMapper reviewMapper,
                               UserBehaviorMapper behaviorMapper, RecExposureMapper exposureMapper, KbDocumentMapper docMapper,
                               KbDocumentVersionMapper versionMapper, PasswordEncoder passwordEncoder, TransactionTemplate tx,
                               AiProperties aiProperties, AttributionService attributionService,
                               DataSource dataSource, RecJobService recJobService) {
        this.userMapper = userMapper;
        this.preferenceMapper = preferenceMapper;
        this.addressMapper = addressMapper;
        this.categoryMapper = categoryMapper;
        this.productMapper = productMapper;
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.logMapper = logMapper;
        this.reviewMapper = reviewMapper;
        this.behaviorMapper = behaviorMapper;
        this.exposureMapper = exposureMapper;
        this.docMapper = docMapper;
        this.versionMapper = versionMapper;
        this.passwordEncoder = passwordEncoder;
        this.tx = tx;
        this.aiProperties = aiProperties;
        this.attributionService = attributionService;
        this.dataSource = dataSource;
        this.recJobService = recJobService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!demoEnabled) return;
        if (demoReset) {
            log.warn("DEMO_RESET 已启用：将清空演示数据表并重新生成演示数据（仅用于演示环境）");
            try (Connection conn = dataSource.getConnection()) {
                ScriptUtils.executeSqlScript(conn, new ClassPathResource("db/reset-demo.sql"));
            } catch (Exception e) {
                log.error("重置演示数据失败，已跳过本次初始化", e);
                return;
            }
        }
        Long users = userMapper.selectCount(null);
        if (users != null && users > 0) return;
        long start = System.currentTimeMillis();
        try {
            tx.executeWithoutResult(status -> seed());
            try {
                attributionService.attribute();
            } catch (Exception e) {
                log.warn("初始化曝光归因失败（将由定时任务重试）: {}", e.getMessage());
            }
            seededThisRun = true;
            log.info("演示数据初始化完成，耗时 {} ms", System.currentTimeMillis() - start);
        } catch (Exception e) {
            log.error("演示数据初始化失败，事务已回滚", e);
        }
    }

    /** 应用就绪且启动恢复完成后（StartupRecovery @Order(0)），为新生成的演示数据异步触发推荐离线计算与评测。 */
    @EventListener(ApplicationReadyEvent.class)
    @Order(10)
    public void bootstrapComputeJobs() {
        if (!seededThisRun) return;
        for (String type : List.of("REC_STAT", "REC_SIMILARITY", "REC_PROFILE_FULL", "REC_EVAL")) {
            try {
                Map<String, Object> job = recJobService.trigger(type, null);
                log.info("初始化演示数据后自动触发推荐任务 {} jobId={}", type, job.get("jobId"));
            } catch (Exception e) {
                log.warn("初始化后自动触发推荐任务 {} 失败: {}", type, e.getMessage());
            }
        }
    }

    private void seed() {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        LocalDateTime t1 = today.atStartOfDay();
        LocalDateTime t0 = t1.minusDays(7);
        LocalDateTime trainStart = t0.minusDays(30);

        // 1. 管理员与普通用户
        Entities.User admin = new Entities.User();
        admin.setUsername("admin");
        admin.setPasswordHash(passwordEncoder.encode(adminInitPassword));
        admin.setNickname("系统管理员");
        admin.setRole("ADMIN");
        admin.setStatus("ENABLED");
        admin.setTokenVersion(0);
        admin.setCreatedAt(now.minusDays(60));
        admin.setUpdatedAt(now.minusDays(60));
        userMapper.insert(admin);

        String demoHash = passwordEncoder.encode("Demo@123456");
        List<Entities.User> demoUsers = new ArrayList<>();
        for (int i = 0; i < 32; i++) {
            Entities.User u = new Entities.User();
            u.setUsername(String.format("demo%02d", i + 1));
            u.setPasswordHash(demoHash);
            u.setNickname(USER_NICKNAMES[i]);
            u.setPhone(String.format("1380000%04d", i + 1));
            u.setEmail(String.format("demo%02d@example.com", i + 1));
            u.setRole("USER");
            u.setStatus("ENABLED");
            u.setTokenVersion(0);
            u.setCreatedAt(now.minusDays(50 - i));
            u.setUpdatedAt(now.minusDays(50 - i));
            userMapper.insert(u);
            demoUsers.add(u);
        }

        // 2. 分类（8 个一级、16 个二级）
        List<List<Entities.ProductCategory>> childrenByParent = new ArrayList<>();
        List<Entities.ProductCategory> allChildren = new ArrayList<>();
        int sort = 1;
        for (int p = 0; p < CATEGORY_NAMES.length; p++) {
            Entities.ProductCategory parent = new Entities.ProductCategory();
            parent.setParentId(0L);
            parent.setLevel(1);
            parent.setName(CATEGORY_NAMES[p]);
            parent.setSortNo(sort++);
            parent.setStatus("ENABLED");
            parent.setCreatedAt(now.minusDays(60));
            parent.setUpdatedAt(now.minusDays(60));
            categoryMapper.insert(parent);
            List<Entities.ProductCategory> list = new ArrayList<>();
            int childSort = 1;
            for (String childName : CHILD_CATEGORIES[p]) {
                Entities.ProductCategory child = new Entities.ProductCategory();
                child.setParentId(parent.getId());
                child.setLevel(2);
                child.setName(childName);
                child.setSortNo(childSort++);
                child.setStatus("ENABLED");
                child.setCreatedAt(now.minusDays(60));
                child.setUpdatedAt(now.minusDays(60));
                categoryMapper.insert(child);
                list.add(child);
                allChildren.add(child);
            }
            childrenByParent.add(list);
        }

        // 3. 商品：16*4 主商品 + 2 售罄 + 2 草稿 + 2 下架
        List<Entities.Product> mainProducts = new ArrayList<>();
        List<Entities.Product> regularProducts = new ArrayList<>();
        Set<Long> newProductIds = new HashSet<>();
        for (int c = 0; c < allChildren.size(); c++) {
            Entities.ProductCategory child = allChildren.get(c);
            String[] imgs = CHILD_IMAGES[c];
            for (int l = 0; l < 4; l++) {
                String[] parts = PRODUCT_DATA[c][l].split("\\|");
                boolean newFlag = c < 12 && l == 0;
                int globalIndex = c * 4 + l + 1;
                BigDecimal price = new BigDecimal(parts[1]);
                BigDecimal original = new BigDecimal(parts[2]);
                List<String> tags = Arrays.asList(parts[5].split(","));
                String mainImgName = imgs[l % imgs.length];
                String mainImage = "/uploads/products/" + mainImgName + ".svg";
                List<String> images = new ArrayList<>();
                images.add(mainImage);
                if (imgs.length > 1) {
                    String second = "/uploads/products/" + imgs[(l + 1) % imgs.length] + ".svg";
                    if (!second.equals(mainImage)) images.add(second);
                }
                List<Map<String, String>> attrs = new ArrayList<>();
                attrs.add(Map.of("name", "品牌", "value", parts[3]));
                attrs.add(Map.of("name", "产地", "value", "中国大陆"));
                attrs.add(Map.of("name", "质保", "value", newFlag ? "按国家三包规定" : "一年质保"));
                Entities.Product prod = new Entities.Product();
                prod.setCategoryId(child.getId());
                prod.setName(parts[0]);
                prod.setSubtitle(parts[4]);
                prod.setBrand(parts[3]);
                prod.setPrice(price);
                prod.setOriginalPrice(original);
                prod.setStock(newFlag ? 80 + (c * 7) % 60 : 70 + (globalIndex * 17) % 120);
                prod.setUnit("件");
                prod.setMainImage(mainImage);
                prod.setImages(JsonUtils.toJson(images));
                prod.setDescription(parts[6] + " 商品为拾光优选自营，严格把控品质，支持七天无理由退换（模拟演示规则）。");
                prod.setTags(JsonUtils.toJson(tags));
                prod.setAttributes(JsonUtils.toJson(attrs));
                prod.setSearchText(buildSearchText(parts[0], parts[4], parts[3], tags, child.getName()));
                prod.setStatus("ON_SALE");
                prod.setSalesCount(0);
                prod.setFavoriteCount(0);
                prod.setReviewCount(0);
                prod.setRatingAvg(BigDecimal.ZERO.setScale(2));
                prod.setVersion(0);
                LocalDateTime createdAt = newFlag ? now.minusDays(2 + (c % 11)).minusHours(3) : now.minusDays(35 + (globalIndex % 45));
                prod.setCreatedAt(createdAt);
                prod.setUpdatedAt(createdAt);
                productMapper.insert(prod);
                mainProducts.add(prod);
                if (newFlag) newProductIds.add(prod.getId());
                else regularProducts.add(prod);
            }
        }
        // 售罄（ON_SALE stock=0）
        Entities.Product sold1 = insertExtraProduct(now, allChildren.get(0).getId(), "限定礼盒降噪耳机", "礼盒装降噪耳机，送礼自用皆宜", "声屿",
                new BigDecimal("499"), new BigDecimal("599"), 0, "ON_SALE", "/uploads/products/headphone.svg",
                List.of("礼盒", "降噪", "限定"), allChildren.get(0).getName(), true);
        Entities.Product sold2 = insertExtraProduct(now, allChildren.get(6).getId(), "典藏手冲茶礼盒", "精选茶样与手冲器具组合", "山露",
                new BigDecimal("199"), new BigDecimal("259"), 0, "ON_SALE", "/uploads/products/tea.svg",
                List.of("礼盒", "茶叶", "手冲"), allChildren.get(6).getName(), true);
        insertExtraProduct(now, allChildren.get(1).getId(), "便携智能投影仪（草稿）", "小巧便携的桌面投影仪", "声屿",
                new BigDecimal("899"), new BigDecimal("1099"), 20, "DRAFT", "/uploads/products/speaker.svg",
                List.of("投影仪", "便携", "新品"), allChildren.get(1).getName(), false);
        insertExtraProduct(now, allChildren.get(6).getId(), "冷萃茶饮礼盒（草稿）", "冷萃茶饮组合装", "醒木",
                new BigDecimal("129"), new BigDecimal("159"), 30, "DRAFT", "/uploads/products/tea.svg",
                List.of("冷萃", "茶饮", "礼盒"), allChildren.get(6).getName(), false);
        insertExtraProduct(now, allChildren.get(2).getId(), "旧款运动手环", "已下架旧款运动手环", "轻动",
                new BigDecimal("129"), new BigDecimal("169"), 15, "OFF_SHELF", "/uploads/products/watch.svg",
                List.of("手环", "旧款"), allChildren.get(2).getName(), false);
        insertExtraProduct(now, allChildren.get(3).getId(), "旧款玻璃保温杯", "已下架旧款玻璃保温杯", "暖屿",
                new BigDecimal("79"), new BigDecimal("99"), 25, "OFF_SHELF", "/uploads/products/bottle.svg",
                List.of("保温杯", "旧款"), allChildren.get(3).getName(), false);

        // 4. 地址与购物偏好
        for (int i = 0; i < demoUsers.size(); i++) {
            Entities.User u = demoUsers.get(i);
            Entities.UserAddress a = new Entities.UserAddress();
            a.setUserId(u.getId());
            a.setReceiverName(u.getNickname().length() > 20 ? u.getNickname().substring(0, 12) : u.getNickname());
            a.setPhone(String.format("1380000%04d", i + 1));
            a.setProvince("浙江省");
            a.setCity("杭州市");
            a.setDistrict(i % 2 == 0 ? "西湖区" : "滨江区");
            a.setDetailAddress("文三路" + (100 + i) + "号创意园" + ((i % 5) + 1) + "幢" + ((i % 6) + 1) + "0" + ((i % 4) + 1) + "室");
            a.setIsDefault(1);
            a.setCreatedAt(now.minusDays(30));
            a.setUpdatedAt(now.minusDays(30));
            addressMapper.insert(a);
            if (i == 0) {
                Entities.UserAddress b = new Entities.UserAddress();
                b.setUserId(u.getId());
                b.setReceiverName("林小满");
                b.setPhone("13800000001");
                b.setProvince("浙江省");
                b.setCity("杭州市");
                b.setDistrict("余杭区");
                b.setDetailAddress("文一西路998号未来社区3幢502室");
                b.setIsDefault(0);
                b.setCreatedAt(now.minusDays(10));
                b.setUpdatedAt(now.minusDays(10));
                addressMapper.insert(b);
            }
        }
        // 偏好：demo01..demo06 设置购物偏好（demo07 起无显式偏好，便于体验冷启动）
        long[] prefCats = {allChildren.get(0).getId(), allChildren.get(1).getId(), allChildren.get(3).getId(), allChildren.get(10).getId(), allChildren.get(11).getId(), allChildren.get(12).getId()};
        long[][] prefCatIds = {{prefCats[0]}, {prefCats[1]}, {prefCats[2], allChildren.get(6).getId()}, {prefCats[3]}, {prefCats[4]}, {prefCats[5], allChildren.get(13).getId()}};
        double[][] budgets = {{50, 350}, {30, 300}, {30, 200}, {50, 220}, {40, 300}, {20, 120}};
        String[][] prefTags = {{"蓝牙", "降噪"}, {"办公", "无线"}, {"保温杯", "茶叶"}, {"保湿", "温和"}, {"健身", "运动"}, {"手账", "阅读"}};
        for (int i = 0; i < 6; i++) {
            Entities.UserPreference pref = new Entities.UserPreference();
            pref.setUserId(demoUsers.get(i).getId());
            List<Long> ids = new ArrayList<>();
            for (long id : prefCatIds[i]) ids.add(id);
            pref.setCategoryIds(JsonUtils.toJson(ids));
            pref.setMinPrice(BigDecimal.valueOf(budgets[i][0]));
            pref.setMaxPrice(BigDecimal.valueOf(budgets[i][1]));
            pref.setTags(JsonUtils.toJson(Arrays.asList(prefTags[i])));
            pref.setCreatedAt(now.minusDays(5));
            pref.setUpdatedAt(now.minusDays(5));
            preferenceMapper.insert(pref);
        }

        // 5. 行为数据（约 1.09 万条，覆盖最近 45 天，含训练/测试窗口）
        seedBehaviors(now, t1, t0, trainStart, demoUsers, allChildren, mainProducts, regularProducts, newProductIds);

        // 6. 演示订单（覆盖全部状态，且与商品库存/销量/评价一致）
        seedOrders(now, demoUsers, regularProducts);

        // 7. 推荐曝光（含可见曝光、点击，以及可供归因任务的已点击曝光）与不感兴趣反馈
        seedExposuresAndDislikes(now, demoUsers, regularProducts);

        // 8. 手工知识库文档 6 篇（草稿；配置 AI 密钥后由管理员发布）
        seedKbDocuments(now, admin.getId());
    }

    private Entities.Product insertExtraProduct(LocalDateTime now, Long categoryId, String name, String subtitle, String brand,
                                                BigDecimal price, BigDecimal orig, int stock, String status, String image,
                                                List<String> tags, String categoryName, boolean extra) {
        Entities.Product prod = new Entities.Product();
        prod.setCategoryId(categoryId);
        prod.setName(name);
        prod.setSubtitle(subtitle);
        prod.setBrand(brand);
        prod.setPrice(price);
        prod.setOriginalPrice(orig);
        prod.setStock(stock);
        prod.setUnit("件");
        prod.setMainImage(image);
        prod.setImages(JsonUtils.toJson(List.of(image)));
        prod.setDescription(subtitle + "。拾光优选自营商品，具体以实物为准。");
        prod.setTags(JsonUtils.toJson(tags));
        prod.setAttributes(JsonUtils.toJson(List.of(Map.of("name", "品牌", "value", brand), Map.of("name", "产地", "value", "中国大陆"))));
        prod.setSearchText(buildSearchText(name, subtitle, brand, tags, categoryName));
        prod.setStatus(status);
        prod.setSalesCount(0);
        prod.setFavoriteCount(0);
        prod.setReviewCount(0);
        prod.setRatingAvg(BigDecimal.ZERO.setScale(2));
        prod.setVersion(0);
        prod.setCreatedAt(now.minusDays(20));
        prod.setUpdatedAt(now.minusDays(20));
        productMapper.insert(prod);
        return prod;
    }

    private String buildSearchText(String name, String subtitle, String brand, List<String> tags, String catName) {
        String text = name + " " + subtitle + " " + brand + " " + String.join(" ", tags) + " " + catName;
        return text.length() > 1000 ? text.substring(0, 1000) : text;
    }

    private void seedBehaviors(LocalDateTime now, LocalDateTime t1, LocalDateTime t0, LocalDateTime trainStart,
                               List<Entities.User> users, List<Entities.ProductCategory> children, List<Entities.Product> mainProducts,
                               List<Entities.Product> regularProducts, Set<Long> newProductIds) {
        Random rnd = new Random(20261219L);
        // 每个二级分类的 4 个主商品（全局顺序 c*4 + l）
        List<List<Entities.Product>> catProducts = new ArrayList<>();
        for (int c = 0; c < children.size(); c++) {
            List<Entities.Product> list = new ArrayList<>();
            for (int l = 0; l < 4; l++) list.add(mainProducts.get(c * 4 + l));
            catProducts.add(list);
        }
        List<Entities.UserBehavior> all = new ArrayList<>();
        long seq = 1;
        int olderSeconds = 8 * 86400;
        int trainSeconds = 30 * 86400;
        String[] types = {"CLICK", "VIEW", "FAVORITE", "CART", "PURCHASE", "REVIEW"};
        double[] cum = {0.30, 0.58, 0.66, 0.80, 0.90, 1.0};
        for (int ui = 0; ui < users.size(); ui++) {
            Entities.User u = users.get(ui);
            int primary = ui % 16;
            int secondary = (primary + 3 + (ui / 16)) % 16;
            Set<Long> reservedIds = new HashSet<>();
            reservedIds.add(catProducts.get(primary).get(2).getId());
            reservedIds.add(catProducts.get(primary).get(3).getId());

            // 训练窗口 280 条 + 更早 55 条
            for (int n = 0; n < 335; n++) {
                boolean training = n < 280;
                LocalDateTime at;
                if (training) {
                    at = trainStart.plusSeconds(rnd.nextInt(trainSeconds - 60));
                    if (!at.isBefore(t0)) at = t0.minusMinutes(5);
                } else {
                    at = trainStart.minusSeconds(3600L + rnd.nextInt(olderSeconds - 3600));
                }
                int bucket = rnd.nextInt(100);
                int c;
                if (bucket < 62) c = primary;
                else if (bucket < 82) c = secondary;
                else c = rnd.nextInt(16);
                List<Entities.Product> pool = new ArrayList<>();
                for (Entities.Product p : catProducts.get(c)) {
                    if (training && c == primary && reservedIds.contains(p.getId())) continue;
                    pool.add(p);
                }
                Entities.Product prod = pool.get(rnd.nextInt(pool.size()));
                double r = rnd.nextDouble();
                int ti = 0;
                while (ti < cum.length - 1 && r >= cum[ti]) ti++;
                String type = types[ti];
                if (newProductIds.contains(prod.getId()) && (type.equals("PURCHASE") || type.equals("REVIEW"))) {
                    type = rnd.nextBoolean() ? "CLICK" : "VIEW";
                }
                all.add(buildBehavior(u.getId(), seq++, type, prod.getId(), at, rnd, (c == primary || c == secondary) ? "HOME_FEED" : "SEARCH_RESULT"));
            }
            // 测试窗口：2 个训练期未交互商品，每个各 3 条正向行为
            for (int l = 2; l <= 3; l++) {
                Entities.Product prod = catProducts.get(primary).get(l);
                String[] testTypes = {"VIEW", "CLICK", "FAVORITE"};
                for (int k = 0; k < 3; k++) {
                    LocalDateTime at = t0.plusSeconds(3600L + rnd.nextInt(6 * 86400));
                    if (!at.isBefore(t1)) at = t1.minusMinutes(30);
                    all.add(buildBehavior(u.getId(), seq++, testTypes[k], prod.getId(), at, rnd, k == 0 ? "SEARCH_RESULT" : "HOME_FEED"));
                }
            }
        }
        // 分批插入
        for (int i = 0; i < all.size(); i += 500) {
            behaviorMapper.batchInsertIgnore(all.subList(i, Math.min(all.size(), i + 500)));
        }
        log.info("演示行为数据生成 {} 条", all.size());
    }

    private Entities.UserBehavior buildBehavior(Long userId, long seq, String type, Long productId, LocalDateTime at, Random rnd, String scene) {
        Entities.UserBehavior b = new Entities.UserBehavior();
        b.setUserId(userId);
        b.setEventId("seed-b-" + seq);
        b.setBehaviorType(type);
        b.setProductId(productId);
        b.setScene(type.equals("CLICK") || type.equals("VIEW") ? scene : "PRODUCT_DETAIL");
        b.setOccurredAt(at);
        if (type.equals("VIEW")) b.setDwellMs(3000 + rnd.nextInt(60000));
        if (type.equals("CLICK") && ("HOME_FEED".equals(scene))) b.setPosition(1 + rnd.nextInt(12));
        return b;
    }

    private void seedOrders(LocalDateTime now, List<Entities.User> users, List<Entities.Product> regularProducts) {
        List<Entities.UserAddress> addresses = addressMapper.selectList(Wrappers.<Entities.UserAddress>lambdaQuery().orderByAsc(Entities.UserAddress::getUserId));
        Map<Long, Long> addressByUser = new HashMap<>();
        for (Entities.UserAddress a : addresses) addressByUser.putIfAbsent(a.getUserId(), a.getId());
        String[] statuses = {"PENDING_PAYMENT", "PENDING_PAYMENT", "PAID", "PAID", "PAID", "SHIPPED", "SHIPPED",
                "COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "COMPLETED", "CANCELLED", "CANCELLED", "CANCELLED", "CANCELLED"};
        List<String> reviewContents = List.of(
                "实物和描述一致，做工细致，日常使用很方便，物流也很快。",
                "包装很用心，质感超出预期，用了几天体验不错，会回购。",
                "颜色很清新，尺寸大小合适，性价比不错，推荐给朋友了。",
                "整体满意，细节处理到位，客服回复也很及时，值得推荐。",
                "收到后试用了一下，功能符合需求，做工扎实，好评。",
                "外观简洁大方，使用起来很顺手，日常使用完全够用。");
        Set<Long> affectedProducts = new LinkedHashSet<>();
        int orderSeq = 1;
        int reviewSeq = 0;
        for (int oi = 0; oi < statuses.length; oi++) {
            String status = statuses[oi];
            int userIdx = oi % 8;
            Entities.User user = users.get(userIdx);
            Entities.UserAddress addr = addressMapper.selectById(addressByUser.get(user.getId()));
            LocalDateTime created;
            if ("PENDING_PAYMENT".equals(status)) {
                created = now.minusMinutes(6 + oi * 2L);
            } else {
                int daysAgo = switch (status) {
                    case "PAID" -> 2 + oi % 3;
                    case "SHIPPED" -> 5 + oi % 3;
                    case "COMPLETED" -> 9 + oi % 6;
                    default -> 3 + oi % 8;
                };
                created = now.minusDays(daysAgo).withHour(10 + (oi % 8)).withMinute(15 + (oi * 7) % 40).withSecond(0).withNano(0);
            }
            LocalDateTime paidAt = ("PENDING_PAYMENT".equals(status) || "CANCELLED".equals(status) && oi < 14) ? null : created.plusMinutes(6);
            boolean paidCancelled = "CANCELLED".equals(status) && oi >= 14;
            if (paidCancelled) paidAt = created.plusMinutes(6);
            LocalDateTime shippedAt = ("SHIPPED".equals(status) || "COMPLETED".equals(status)) ? paidAt.plusDays(1) : null;
            LocalDateTime completedAt = "COMPLETED".equals(status) ? shippedAt.plusDays(1) : null;
            LocalDateTime cancelledAt = "CANCELLED".equals(status) ? (paidCancelled ? created.plusHours(3) : created.plusMinutes(15)) : null;

            // 选 1-2 个常规商品（避开新品）
            int count = 1 + (oi % 2);
            List<Entities.Product> picked = new ArrayList<>();
            Set<Long> pickedIds = new HashSet<>();
            int cursor = (oi * 5 + userIdx * 3) % regularProducts.size();
            while (picked.size() < count) {
                Entities.Product p = regularProducts.get(cursor % regularProducts.size());
                cursor += 7;
                if (pickedIds.add(p.getId())) picked.add(p);
            }
            List<Entities.OrderItem> items = new ArrayList<>();
            BigDecimal total = BigDecimal.ZERO;
            for (int k = 0; k < picked.size(); k++) {
                Entities.Product p = picked.get(k);
                int qty = 1 + ((oi + k) % 2);
                Entities.OrderItem it = new Entities.OrderItem();
                it.setProductId(p.getId());
                it.setProductName(p.getName());
                it.setProductImage(p.getMainImage());
                it.setCategoryId(p.getCategoryId());
                it.setPrice(p.getPrice());
                it.setQuantity(qty);
                it.setSubtotal(p.getPrice().multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
                it.setCreatedAt(created);
                total = total.add(it.getSubtotal());
                items.add(it);
            }
            Entities.TradeOrder order = new Entities.TradeOrder();
            order.setOrderNo("ORD" + created.format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + String.format("%04d", 1000 + oi * 37 % 9000));
            order.setUserId(user.getId());
            order.setIdempotencyKey("seed-order-" + String.format("%04d", orderSeq++) + "-demo-key");
            order.setStatus(status);
            order.setTotalAmount(total.setScale(2, RoundingMode.HALF_UP));
            order.setReceiverName(addr.getReceiverName());
            order.setReceiverPhone(addr.getPhone());
            order.setReceiverAddress(addr.getProvince() + addr.getCity() + addr.getDistrict() + addr.getDetailAddress());
            order.setRemark(oi % 3 == 0 ? "请工作日送达，放前台即可" : null);
            order.setExpiresAt(created.plusMinutes(30));
            order.setPaidAt(paidAt);
            order.setShippedAt(shippedAt);
            order.setCompletedAt(completedAt);
            order.setCancelledAt(cancelledAt);
            order.setCancelReason("CANCELLED".equals(status) ? (paidCancelled ? "不想要了" : "拍错了") : null);
            if (shippedAt != null) {
                order.setShippingCompany(oi % 2 == 0 ? "顺丰速运" : "中通快递");
                order.setTrackingNo((oi % 2 == 0 ? "SF" : "ZT") + String.format("%010d", 20260000 + oi * 137));
            }
            order.setVersion(0);
            order.setCreatedAt(created);
            order.setUpdatedAt(completedAt != null ? completedAt : (cancelledAt != null ? cancelledAt : (shippedAt != null ? shippedAt : (paidAt != null ? paidAt : created))));
            orderMapper.insert(order);

            // 状态日志
            addLog(order.getId(), null, "PENDING_PAYMENT", "USER", user.getId(), "用户提交订单", created);
            if (paidAt != null) addLog(order.getId(), "PENDING_PAYMENT", "PAID", "USER", user.getId(), "用户模拟支付成功", paidAt);
            if (shippedAt != null) addLog(order.getId(), "PAID", "SHIPPED", "ADMIN", null, "管理员发货：" + order.getShippingCompany() + " " + order.getTrackingNo(), shippedAt);
            if (completedAt != null) addLog(order.getId(), "SHIPPED", "COMPLETED", "USER", user.getId(), "用户确认收货", completedAt);
            if ("CANCELLED".equals(status)) {
                addLog(order.getId(), paidCancelled ? "PAID" : "PENDING_PAYMENT", "CANCELLED", "USER", user.getId(),
                        paidCancelled ? "用户取消已支付订单（模拟退款）" : "用户取消未支付订单", cancelledAt);
            }

            // 插入订单项并维护库存/销量
            for (Entities.OrderItem it : items) {
                it.setOrderId(order.getId());
                orderItemMapper.insert(it);
                if (!"CANCELLED".equals(status)) {
                    productMapper.update(null, Wrappers.<Entities.Product>lambdaUpdate().eq(Entities.Product::getId, it.getProductId())
                            .setSql("stock = GREATEST(0, stock - " + it.getQuantity() + ")"));
                }
                if ("PAID".equals(status) || "SHIPPED".equals(status) || "COMPLETED".equals(status)) {
                    productMapper.update(null, Wrappers.<Entities.Product>lambdaUpdate().eq(Entities.Product::getId, it.getProductId())
                            .setSql("sales_count = sales_count + " + it.getQuantity()));
                }
            }

            // 已完成订单生成评价（每条已完成订单最多 1 条评价，含匿名/带图）
            if ("COMPLETED".equals(status) && oi <= 10) {
                Entities.OrderItem it = items.get(0);
                if (oi % 6 != 4 || oi == 11) {
                    Entities.Review r = new Entities.Review();
                    r.setOrderItemId(it.getId());
                    r.setOrderId(order.getId());
                    r.setUserId(user.getId());
                    r.setProductId(it.getProductId());
                    r.setRating(4 + (oi % 2));
                    r.setContent(reviewContents.get(reviewSeq % reviewContents.size()));
                    List<String> imgs = new ArrayList<>();
                    if (oi % 2 == 0) imgs.add(it.getProductImage());
                    r.setImages(imgs.isEmpty() ? null : JsonUtils.toJson(imgs));
                    r.setAnonymous(oi % 3 == 0 ? 1 : 0);
                    r.setStatus("VISIBLE");
                    r.setCreatedAt(completedAt.plusHours(2));
                    r.setUpdatedAt(completedAt.plusHours(2));
                    reviewMapper.insert(r);
                    affectedProducts.add(it.getProductId());
                    reviewSeq++;
                }
            }
        }
        // 重算被评价商品的评分与评价数
        for (Long pid : affectedProducts) {
            List<Entities.Review> visible = reviewMapper.selectList(Wrappers.<Entities.Review>lambdaQuery()
                    .eq(Entities.Review::getProductId, pid).eq(Entities.Review::getStatus, "VISIBLE"));
            int cnt = visible.size();
            BigDecimal avg = cnt == 0 ? BigDecimal.ZERO.setScale(2)
                    : BigDecimal.valueOf(visible.stream().mapToInt(Entities.Review::getRating).sum()).divide(BigDecimal.valueOf(cnt), 2, RoundingMode.HALF_UP);
            productMapper.update(null, Wrappers.<Entities.Product>lambdaUpdate().eq(Entities.Product::getId, pid)
                    .set(Entities.Product::getReviewCount, cnt).set(Entities.Product::getRatingAvg, avg));
        }
    }

    private void addLog(Long orderId, String from, String to, String opType, Long opId, String remark, LocalDateTime at) {
        Entities.OrderStatusLog l = new Entities.OrderStatusLog();
        l.setOrderId(orderId);
        l.setFromStatus(from);
        l.setToStatus(to);
        l.setOperatorType(opType);
        l.setOperatorId(opId);
        l.setRemark(remark);
        l.setCreatedAt(at);
        logMapper.insert(l);
    }

    private void seedExposuresAndDislikes(LocalDateTime now, List<Entities.User> users, List<Entities.Product> regularProducts) {
        // 已支付订单对应的点击曝光（clicked_at <= paid_at 且 7 天内），用于曝光归因演示
        List<Entities.TradeOrder> paidOrders = orderMapper.selectList(Wrappers.<Entities.TradeOrder>lambdaQuery()
                .eq(Entities.TradeOrder::getStatus, "PAID").orderByAsc(Entities.TradeOrder::getPaidAt));
        int reqSeq = 0;
        for (Entities.TradeOrder order : paidOrders) {
            List<Entities.OrderItem> items = orderItemMapper.selectList(Wrappers.<Entities.OrderItem>lambdaQuery().eq(Entities.OrderItem::getOrderId, order.getId()));
            if (items.isEmpty()) continue;
            Entities.OrderItem first = items.get(0);
            String requestId = String.format("%032x", 0x5e00000000000000L + (++reqSeq));
            LocalDateTime paidAt = order.getPaidAt();
            LocalDateTime createdAt = paidAt.minusHours(4);
            insertExposure(requestId, order.getUserId(), "HOME_FEED", first.getProductId(), first.getCategoryId(), 1, "HOT_GLOBAL",
                    createdAt, createdAt.plusMinutes(3), paidAt.minusHours(3), null);
        }
        // 通用曝光请求（部分可见、部分点击、部分归因由任务处理）
        for (int r = 0; r < 4; r++) {
            Entities.User u = users.get(r + 1);
            String requestId = String.format("%032x", 0x5e00000000000100L + r);
            LocalDateTime createdAt = now.minusDays(1 + r % 3).withHour(14 + r).withMinute(10).withSecond(0).withNano(0);
            for (int k = 0; k < 4; k++) {
                Entities.Product p = regularProducts.get((r * 9 + k * 5 + 2) % regularProducts.size());
                LocalDateTime viewed = k <= 1 ? createdAt.plusSeconds(8) : null;
                LocalDateTime clicked = k == 0 ? createdAt.plusSeconds(20) : null;
                insertExposure(requestId, u.getId(), "HOME_FEED", p.getId(), p.getCategoryId(), k + 1,
                        k == 0 ? "HOT_GLOBAL" : "PREFERENCE_CATEGORY", createdAt, viewed, clicked, null);
            }
        }
        // 5 条“不感兴趣”
        for (int i = 0; i < 5; i++) {
            Entities.Product p = regularProducts.get((i * 11 + 6) % regularProducts.size());
            Entities.UserBehavior b = new Entities.UserBehavior();
            b.setUserId(users.get(i).getId());
            b.setEventId("seed-dislike-" + (i + 1));
            b.setBehaviorType("DISLIKE");
            b.setProductId(p.getId());
            b.setScene("HOME_FEED");
            b.setOccurredAt(now.minusDays(1 + (i % 3)).minusHours(1));
            behaviorMapper.insert(b);
        }
    }

    private void insertExposure(String requestId, Long userId, String scene, Long productId, Long categoryId, int rank, String reasonCode,
                                LocalDateTime createdAt, LocalDateTime viewedAt, LocalDateTime clickedAt, LocalDateTime orderedAt) {
        Entities.RecExposure e = new Entities.RecExposure();
        e.setRequestId(requestId);
        e.setUserId(userId);
        e.setScene(scene);
        e.setProductId(productId);
        e.setCategoryId(categoryId);
        e.setConfigVersion(1);
        e.setRecallSources("[\"hot\"]");
        e.setScore(BigDecimal.valueOf(0.9).setScale(6, RoundingMode.HALF_UP));
        e.setRankNo(rank);
        e.setReasonCode(reasonCode);
        e.setCreatedAt(createdAt);
        e.setViewedAt(viewedAt);
        e.setClickedAt(clickedAt);
        e.setOrderedAt(orderedAt);
        exposureMapper.insert(e);
    }

    private void seedKbDocuments(LocalDateTime now, Long adminId) {
        String[][] docs = {
                {"常见问题 FAQ", "FAQ", """
                        # 常见问题 FAQ

                        ## 下单与支付

                        ### 如何下单？
                        选购商品后点击加入购物车或立即购买，进入结算页选择收货地址并提交订单，订单创建后需在 30 分钟内完成模拟支付。本系统为演示商城，支付为“模拟支付”，不接入任何真实支付渠道，不会产生真实扣款。

                        ### 为什么订单超过 30 分钟未支付会被取消？
                        订单创建后会占用库存，系统会在支付截止时间后自动取消超时未支付订单并回补库存。超时取消的订单不能继续支付，需要重新下单。

                        ### 支持哪些支付方式？
                        本系统仅提供模拟支付，用于演示完整交易流程，不支持真实银行卡、第三方钱包或分期支付。

                        ## 订单与售后

                        ### 如何取消订单？
                        待支付订单和已支付但尚未发货的订单可以在“我的订单”中申请取消。已发货或已完成的订单不可取消，请确认收货后按页面指引处理。已支付订单取消时仅做“模拟退款”记录，不涉及真实资金退回。

                        ### 订单多久发货？
                        模拟支付成功后订单进入待发货状态，管理员在后台完成发货并填写物流公司与运单号，用户可在订单详情中查看物流信息与状态时间线。

                        ### 如何确认收货与评价？
                        订单发货后，用户可在订单详情点击确认收货；订单状态变为已完成且尚未评价的订单项可提交评分与评价内容，每个订单项只能评价一次。

                        ## 账户与偏好

                        ### 如何设置购物偏好？
                        登录后在“个人中心—资料与偏好”中选择最多 5 个偏好分类、填写预算范围并添加偏好标签，保存后首页推荐会体现你的偏好。

                        ### 如何修改密码？
                        在“个人中心—资料与偏好”的安全设置中验证旧密码后设置新密码。修改成功后需要重新登录。

                        ## 隐私与推荐

                        ### 推荐系统会使用哪些数据？
                        推荐系统会使用你的浏览、收藏、加购、购买、评价等行为以及你主动填写的购物偏好，用于生成个性化推荐与统计指标；搜索关键词仅用于搜索分析。
                        """, "FAQ"},
                {"配送说明", "POLICY", """
                        # 配送说明

                        ## 配送范围与时效
                        本系统为演示商城，商品由平台自营统一发货，支持中国大陆地区配送。订单支付成功后进入待发货状态，管理员会在后台完成发货并填写物流公司与运单号。页面展示的物流信息为演示数据，不提供真实承运商轨迹查询接口。

                        ## 运费与包装
                        所有商品均按页面标价结算，本系统不设置运费与优惠活动。商品采用适合运输的包装方式发货，如遇外观破损请在确认收货前联系人工留言说明情况。

                        ## 物流信息查看
                        发货后，用户可在“我的订单—订单详情”查看物流公司、运单号与状态时间线；也可以在 AI 客服中询问自己的订单物流，AI 只会查询当前登录用户本人的订单并做必要脱敏。

                        ## 签收与确认
                        收到商品后请及时检查外观与数量，确认无误后在订单详情点击确认收货。已发货订单不支持取消；如商品存在疑问，可通过“我的工单”提交人工留言，人工将在工作时间内处理，非实时在线回复。
                        """, "POLICY"},
                {"订单取消、模拟支付与退款说明", "POLICY", """
                        # 订单取消、模拟支付与退款说明

                        ## 模拟支付说明
                        本系统仅提供“模拟支付”功能，用于演示订单状态流转，不对接任何真实支付机构，不会产生真实扣款或支付流水。点击模拟支付后订单由待支付变为待发货，同时记录支付时间并增加商品销量。

                        ## 可取消的订单
                        待支付订单与已支付但尚未发货的订单可以取消；已发货、已完成或已取消的订单不能再次取消。待支付订单超过 30 分钟未支付会被系统自动取消并回补库存。

                        ## 取消后的库存与销量
                        取消待支付订单时，系统回补订单占用的库存；取消已支付未发货订单时，系统同时回补库存并回退销量。管理员也可以在后台取消待支付或已支付未发货订单并填写原因，操作会记录在订单状态时间线中。

                        ## 模拟退款说明
                        已支付订单取消时，系统在状态日志中备注“模拟退款”，仅表示业务状态回退，不涉及真实资金退回、真实退款流水或到账时效。本系统不支持部分退款、价保、优惠券与积分等未提供的能力。

                        ## 发货后的问题
                        订单发货后不可取消，请确认收货后通过人工工单说明问题；人工留言为异步处理，将在工作时间内回复。
                        """, "POLICY"},
                {"隐私与信息使用说明", "POLICY", """
                        # 隐私与信息使用说明

                        ## 我们收集哪些信息
                        为了提供购物与推荐服务，系统会保存你主动填写的账号资料、收货地址、购物偏好，以及浏览、收藏、加购、购买、评价等站内行为记录；同时保存 AI 会话消息与工单记录，用于问题追溯与服务改进。

                        ## 行为数据如何被使用
                        行为数据用于生成个性化推荐、商品热度统计与离线评测。推荐算法使用最近 90 天的行为并做时间衰减与去重，30 天内已购买或标记“不感兴趣”的商品会被过滤。游客不会产生个性化推荐曝光记录。

                        ## 数据如何被保护
                        发送给 AI 模型前，系统会对手机号、身份证号、银行卡号进行掩码处理；AI 查询订单时只会返回当前用户本人的订单，并隐藏完整地址与部分手机号。系统不会向 AI 模型提供你的登录密码或完整收货地址。

                        ## 会话与工单记录
                        你可以逻辑删除自己的 AI 会话，删除后用户端不再可见；工单关闭后会保留记录与 AI 场景快照作为服务凭证。人工工单为异步留言，将在工作时间内处理，不是实时在线客服。

                        ## 你的选择
                        你可以在个人中心修改资料、偏好与收货地址；如需了解推荐依据，可在推荐卡片上查看推荐理由，或对不感兴趣的商品进行反馈。
                        """, "POLICY"},
                {"账户、下单与评价操作指南", "GUIDE", """
                        # 账户、下单与评价操作指南

                        ## 注册与登录
                        使用 4–20 位字母开头的用户名注册，密码需为 8–32 位且同时包含字母和数字。连续 5 次输入错误密码后账号会临时锁定 10 分钟；如账号被管理员禁用，将无法登录并需要联系管理员。

                        ## 修改资料与偏好
                        登录后可在“个人中心”修改昵称、邮箱、手机号与头像。购物偏好最多选择 5 个启用的二级分类、0–10 个偏好标签，并可选填预算下限与上限。偏好保存后，首页“猜你喜欢”会优先展示符合偏好的商品。

                        ## 购物车与下单
                        同一商品重复加入购物车会累加数量，单商品数量范围为 1–99 且不能超过实时库存，购物车最多保存 50 种不同商品。结算时选择本人收货地址，订单金额由服务端根据实时售价计算，提交订单后请在 30 分钟内完成模拟支付。

                        ## 评价与晒图
                        订单确认收货后状态变为已完成，未评价的订单项可以提交 1–5 星评分、5–500 字评价内容以及最多 3 张图片，可选择匿名展示。每个订单项仅能评价一次，提交后不可修改或删除；管理员隐藏违规评价后，该评价不再展示在商品页。

                        ## 转人工与工单
                        遇到 AI 无法解决的问题时，可在 AI 客服页面点击“转人工（留言）”或确认 AI 生成的工单草稿。人工留言将在工作时间内处理，非实时在线；可在“我的工单”中查看回复、继续补充留言或关闭工单。
                        """, "GUIDE"},
                {"商品保养通识", "GUIDE", """
                        # 商品保养通识

                        ## 保温杯与玻璃杯
                        钛合金或不锈钢保温杯首次使用前可用温水加少量中性清洁剂清洗，建议使用软布擦拭，避免钢丝球摩擦内胆与杯口密封圈。玻璃随行杯应避免骤冷骤热与磕碰，茶水分离滤网使用后及时冲洗并晾干。

                        ## 灯具与电子商品
                        台灯与氛围灯应放置在平稳、通风处，避免长时间覆盖散热孔。清洁时先断开电源，用干燥软布擦拭灯体与灯罩。蓝牙耳机、音箱等电子产品应避免进水受潮，定期检查充电接口并避免长时间满电存放。

                        ## 纺织与箱包
                        针织毛毯、水洗棉四件套建议使用中性洗涤剂冷水轻柔洗涤，深浅色分开，避免长时间浸泡与暴晒。帆布包与双肩包局部污渍可用软毛刷轻刷后阴干，避免机洗与高温烘干。

                        ## 护肤与彩妆
                        护肤品与彩妆开封后请留意包装上的使用期限标识，置于阴凉干燥处，避免阳光直射与高温环境；使用前建议先在耳后或手腕内侧小范围试用，如有不适请停止使用。

                        ## 运动器材与玩具
                        哑铃、阻力带等运动器材使用后擦干汗渍，置于通风处；瑜伽垫避免尖锐物品划伤。木质与积木类玩具可用微湿软布擦拭并晾干，避免暴晒与长时间浸水。
                        """, "GUIDE"}
        };
        for (String[] d : docs) {
            Entities.KbDocument doc = new Entities.KbDocument();
            doc.setTitle(d[0]);
            doc.setDocType(d[1]);
            doc.setSourceType("MANUAL");
            doc.setStatus("DRAFT");
            doc.setCreatedBy(adminId);
            doc.setCreatedAt(now.minusDays(4));
            doc.setUpdatedAt(now.minusDays(4));
            docMapper.insert(doc);
            Entities.KbDocumentVersion v = new Entities.KbDocumentVersion();
            v.setDocumentId(doc.getId());
            v.setVersionNo(1);
            v.setStatus("DRAFT");
            v.setContent(d[2].trim());
            v.setContentHash(KbBuildService.sha256(d[2].trim()));
            v.setChunkCount(0);
            v.setCreatedBy(adminId);
            v.setCreatedAt(now.minusDays(4));
            v.setUpdatedAt(now.minusDays(4));
            versionMapper.insert(v);
        }
    }
}
