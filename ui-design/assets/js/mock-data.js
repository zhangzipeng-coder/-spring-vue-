/* ============================================================
   拾光优选 · Mock 演示数据（纯前端，无网络依赖）
   所有数据仅用于 UI 设计稿与交互演示，不代表真实业务数据
   ============================================================ */
(function () {
  var M = {};

  /* ---------- 推荐理由字典 ---------- */
  M.reasons = {
    SIMILAR_BEHAVIOR: { label: '相似行为', cls: '', icon: 'users' },
    CART_COOCCUR: { label: '经常一起买', cls: '', icon: 'shopping-bag' },
    CONTENT_SIMILAR: { label: '内容相似', cls: '', icon: 'layers' },
    COLD_START_PREF: { label: '冷启动偏好', cls: 'reason-chip--pref', icon: 'compass' },
    PREFERENCE_CATEGORY: { label: '偏好品类', cls: 'reason-chip--pref', icon: 'heart' },
    HOT_CATEGORY: { label: '品类热销', cls: 'reason-chip--hot', icon: 'flame' },
    HOT_GLOBAL: { label: '全站热销', cls: 'reason-chip--hot', icon: 'flame' },
    NEW_EXPLORE: { label: '新品探索', cls: 'reason-chip--explore', icon: 'sparkles' },
    AI_FILTER: { label: 'AI 筛选', cls: 'reason-chip--ai', icon: 'bot' }
  };

  /* ---------- 分类（8 个一级，含二级） ---------- */
  M.cats = [
    { id: 'c1', name: '数码影音', icon: 'headphones', desc: '耳机音响 · 智能穿戴', children: [{ name: '耳机音响' }, { name: '智能穿戴' }] },
    { id: 'c2', name: '电脑外设', icon: 'keyboard', desc: '键盘鼠标 · 桌面装备', children: [{ name: '键盘鼠标' }, { name: '显示器支架' }] },
    { id: 'c3', name: '居家日用', icon: 'bed', desc: '床品 · 收纳 · 灯具', children: [{ name: '床品家纺' }, { name: '收纳整理' }, { name: '灯具照明' }, { name: '图书玩具' }] },
    { id: 'c4', name: '水杯茶具', icon: 'cup', desc: '保温杯 · 茶具咖啡', children: [{ name: '水杯餐具' }, { name: '保温杯' }] },
    { id: 'c5', name: '美妆个护', icon: 'drop', desc: '护肤 · 清洁 · 护理', children: [{ name: '护肤清洁' }, { name: '身体护理' }] },
    { id: 'c6', name: '食品饮料', icon: 'coffee', desc: '茶饮冲调 · 休闲零食', children: [{ name: '茶饮冲调' }, { name: '休闲零食' }] },
    { id: 'c7', name: '运动户外', icon: 'dumbbell', desc: '健身器材 · 运动鞋服', children: [{ name: '健身器材' }, { name: '运动鞋服' }] },
    { id: 'c8', name: '箱包配饰', icon: 'bag', desc: '双肩包 · 配饰', children: [{ name: '双肩包' }, { name: '配饰' }] }
  ];

  var IMG = function (n) { return (window.UI && UI.img) ? UI.img(n) : 'assets/img/products/' + n + '.svg'; };

  /* ---------- 商品（24 条） ---------- */
  M.products = [
    {
      id: 'p01', name: '云听 Pro 主动降噪头戴式耳机', sub: '48dB 深度降噪 · 40 小时续航 · 双设备无缝切换',
      brand: '云听', cat: 'c1', subcat: '耳机音响', price: 699, origin: 899, rating: 4.8, reviews: 2361, sales: 12800, stock: 86,
      img: 'headphone', tags: ['主动降噪', '40h 续航', '双设备连接'], badge: '热卖', createdAt: '2026-11-08', status: 'ON', weight: 100,
      reasons: ['HOT_GLOBAL', 'SIMILAR_BEHAVIOR'], desc: '为通勤与专注而生的头戴式降噪耳机。\n采用混合主动降噪架构，最高可抵消 48dB 环境噪声；蛋白皮耳罩配合 268g 轻量机身，长时间佩戴依然舒适。\n支持双设备同时连接，电脑与手机之间自动切换，一次充电可连续播放 40 小时。',
      attrs: [['型号', 'YT-Pro-2026'], ['降噪深度', '最高 48dB'], ['续航时间', '40 小时（关降噪 55 小时）'], ['蓝牙版本', 'Bluetooth 5.4'], ['机身重量', '约 268g'], ['充电接口', 'USB-C / 快充 10 分钟听 4 小时'], ['保修', '12 个月']]
    },
    {
      id: 'p02', name: '栖木 S2 桌面蓝牙音箱', sub: '原木纹理箱体 · 360° 环绕声场 · 12 小时续航',
      brand: '栖木', cat: 'c1', subcat: '耳机音响', price: 329, origin: 399, rating: 4.6, reviews: 864, sales: 5200, stock: 142,
      img: 'speaker', tags: ['桌面音箱', '原木纹理', '低延迟'], badge: '', createdAt: '2026-10-22', status: 'ON', weight: 82,
      reasons: ['CONTENT_SIMILAR', 'PREFERENCE_CATEGORY'], desc: '小体积也有厚实低频。栖木 S2 采用定制 52mm 全频单元与被动振膜，桌面、床头、书架都能自然融入。\n支持蓝牙 5.3 与 AUX 双模式输入，内置 3600mAh 电池，连续播放约 12 小时。',
      attrs: [['型号', 'QM-S2'], ['输出功率', '2 × 15W'], ['蓝牙版本', 'Bluetooth 5.3'], ['续航时间', '约 12 小时'], ['输入方式', '蓝牙 / AUX / USB-C'], ['机身尺寸', '160 × 78 × 82 mm']]
    },
    {
      id: 'p03', name: '拾光 Watch 4 智能运动手表', sub: '1.43 英寸 AMOLED · 血氧心率监测 · 14 天续航',
      brand: '拾光', cat: 'c1', subcat: '智能穿戴', price: 899, origin: 1099, rating: 4.7, reviews: 1520, sales: 7600, stock: 58,
      img: 'watch', tags: ['运动手表', '14 天续航', '5ATM 防水'], badge: '直降 200', createdAt: '2026-11-28', status: 'ON', weight: 92,
      reasons: ['HOT_CATEGORY', 'PREFERENCE_CATEGORY'], desc: '一块能陪你跑完半马、也能陪你开完会的智能手表。\n支持 120+ 种运动模式、全天候心率与血氧监测、睡眠分期分析；1.43 英寸 AMOLED 高亮屏在户外也清晰可见。\n典型使用场景下续航可达 14 天。',
      attrs: [['型号', 'SG-Watch 4'], ['屏幕', '1.43 英寸 AMOLED / 466×466'], ['续航', '典型 14 天'], ['防水等级', '5ATM'], ['运动模式', '120+ 种'], ['表带', '22mm 快拆硅胶表带']]
    },
    {
      id: 'p04', name: '简轴 K68 三模机械键盘', sub: 'Gasket 结构 · 热插拔轴体 · 蓝牙 / 2.4G / 有线',
      brand: '简轴', cat: 'c2', subcat: '键盘鼠标', price: 369, origin: 459, rating: 4.7, reviews: 1102, sales: 6400, stock: 120,
      img: 'keyboard', tags: ['三模连接', 'Gasket 结构', '热插拔'], badge: '', createdAt: '2026-09-18', status: 'ON', weight: 78,
      reasons: ['CONTENT_SIMILAR', 'SIMILAR_BEHAVIOR'], desc: '68 键紧凑布局，给桌面留出更多鼠标空间。\nGasket 缓震结构搭配五层消音填充，敲击手感柔和不空洞；支持全键热插拔，轴体可自由更换。\n蓝牙、2.4G、有线三模连接，最多记忆 4 台设备。',
      attrs: [['型号', 'JZ-K68'], ['布局', '68 键 / 75% 配列'], ['连接方式', '蓝牙 5.1 / 2.4G / Type-C'], ['轴体', '线性轴（热插拔）'], ['电池', '4000mAh'], ['背光', '暖白单色背光']]
    },
    {
      id: 'p05', name: '轻羽 静音无线鼠标', sub: '静音微动 · 双模连接 · 人体工学轻量设计',
      brand: '轻羽', cat: 'c2', subcat: '键盘鼠标', price: 89, origin: 119, rating: 4.5, reviews: 2230, sales: 15800, stock: 320,
      img: 'mouse', tags: ['静音微动', '双模', '62g 轻量'], badge: '热卖', createdAt: '2026-08-30', status: 'ON', weight: 95,
      reasons: ['HOT_GLOBAL', 'CART_COOCCUR'], desc: '图书馆、深夜书房都适用的静音鼠标。\n静音微动将点击噪音降低约 80%，62g 轻量机身配合微弧背线，长时间办公手腕不易疲劳。\n支持 2.4G 与蓝牙双模，一节 5 号电池可用约 12 个月。',
      attrs: [['型号', 'QY-M2'], ['连接方式', '2.4G / 蓝牙 5.0'], ['DPI', '800 / 1200 / 1600 三档'], ['重量', '约 62g（不含电池）'], ['供电', '1 节 5 号电池'], ['按键', '4 键 + 滚轮']]
    },
    {
      id: 'p06', name: '云听 Air 轻量头戴耳机', sub: '轻量 188g · 通透模式 · 40mm 动圈单元',
      brand: '云听', cat: 'c1', subcat: '耳机音响', price: 259, origin: 299, rating: 4.5, reviews: 612, sales: 3800, stock: 0,
      img: 'headphone', tags: ['188g 轻量', '通透模式', '学生优选'], badge: '', createdAt: '2026-07-12', status: 'OFF', weight: 60,
      reasons: ['CONTENT_SIMILAR', 'NEW_EXPLORE'], desc: '专为长时间网课与自习设计的轻量头戴耳机，188g 机身佩戴几乎无压感。\n40mm 动圈单元人声清晰，通透模式让你不错过身边的重要提醒。',
      attrs: [['型号', 'YT-Air'], ['重量', '约 188g'], ['单元', '40mm 动圈'], ['续航', '约 36 小时'], ['蓝牙', 'Bluetooth 5.3'], ['状态', '当前暂时缺货']]
    },
    {
      id: 'p07', name: '暮光 护眼阅读台灯', sub: '国 AA 级照度 · 全光谱灯珠 · 无极调光调色',
      brand: '暮光', cat: 'c3', subcat: '灯具照明', price: 189, origin: 239, rating: 4.7, reviews: 930, sales: 5800, stock: 74,
      img: 'lamp', tags: ['国 AA 级', '全光谱', '无频闪'], badge: '新品', createdAt: '2026-12-02', status: 'ON', weight: 73,
      reasons: ['NEW_EXPLORE', 'PREFERENCE_CATEGORY'], desc: '把自然光搬上书桌。暮光护眼台灯采用全光谱 LED 灯珠，显色指数 Ra95，国 AA 级照度覆盖 1.2m 书桌。\n旋钮支持亮度与色温无极调节，2700K 暖光适合睡前阅读，5000K 冷白光适合专注工作。\n灯头可 180° 折叠，折叠后可当床头氛围灯使用。',
      attrs: [['型号', 'MG-L3'], ['照度等级', '国 AA 级'], ['显色指数', 'Ra ≥ 95'], ['色温范围', '2700K – 5000K'], ['调光方式', '旋钮无极调光'], ['电源', 'USB-C 5V / 2A'], ['建议场景', '书桌 / 床头 / 宿舍']]
    },
    {
      id: 'p08', name: '素白 陶瓷马克杯 380ml', sub: '哑光釉面 · 宽口易清洗 · 可微波可洗碗机',
      brand: '素白', cat: 'c4', subcat: '水杯餐具', price: 59, origin: 79, rating: 4.6, reviews: 1680, sales: 11200, stock: 260,
      img: 'cup', tags: ['哑光釉面', '380ml', '可微波'], badge: '', createdAt: '2026-06-06', status: 'ON', weight: 88,
      reasons: ['CART_COOCCUR', 'PREFERENCE_CATEGORY'], desc: '一只怎么看都舒服的日常马克杯。\n高温陶瓷搭配哑光釉面，握感温润；380ml 容量刚好装下一杯手冲或拿铁。\n杯口做了圆润收边，饮用不磕嘴，也方便清洗。',
      attrs: [['型号', 'SB-Mug380'], ['容量', '380ml'], ['材质', '高温陶瓷'], ['尺寸', '口径 82mm / 高 95mm'], ['适用', '微波炉 / 洗碗机'], ['颜色', '奶白 / 雾青 / 灰蓝']]
    },
    {
      id: 'p09', name: '保温随行杯 500ml', sub: '316L 不锈钢内胆 · 12 小时保温 · 一键开盖',
      brand: '素白', cat: 'c4', subcat: '保温杯', price: 129, origin: 169, rating: 4.7, reviews: 1240, sales: 8300, stock: 165,
      img: 'bottle', tags: ['316L 内胆', '12h 保温', '单手开盖'], badge: '', createdAt: '2026-09-02', status: 'ON', weight: 84,
      reasons: ['PREFERENCE_CATEGORY', 'CART_COOCCUR'], desc: '通勤路上的热水自由。316L 医用级不锈钢内胆，无金属异味，保温 12 小时、保冷 24 小时。\n杯盖单手一键开启并带安全锁，放包里也不易误触漏水。',
      attrs: [['型号', 'SB-B500'], ['容量', '500ml'], ['内胆材质', '316L 不锈钢'], ['保温性能', '12 小时 ≥ 52℃'], ['杯盖', '一键弹盖 + 安全锁'], ['重量', '约 310g']]
    },
    {
      id: 'p10', name: '雾山 明前龙井礼盒 150g', sub: '核心产区 · 手工炒制 · 独立小罐装',
      brand: '雾山', cat: 'c6', subcat: '茶饮冲调', price: 168, origin: 228, rating: 4.8, reviews: 524, sales: 3100, stock: 96,
      img: 'tea', tags: ['明前采摘', '独立小罐', '礼盒装'], badge: '', createdAt: '2026-04-01', status: 'ON', weight: 70,
      reasons: ['PREFERENCE_CATEGORY', 'HOT_CATEGORY'], desc: '来自钱塘核心产区的明前龙井，一芽一叶初展时手工采摘。\n传统辉锅工艺炒制，干茶扁平挺直，冲泡后豆香清雅、回甘明显。\n15 罐独立小包装，每罐 10g，随手一罐刚刚好。',
      attrs: [['品类', '绿茶 · 龙井'], ['净含量', '150g（10g × 15 罐）'], ['采摘时间', '2026 年清明前'], ['产区', '浙江杭州'], ['冲泡建议', '85℃ 水温 / 1:50 茶水比'], ['保质期', '18 个月']]
    },
    {
      id: 'p11', name: '清润 氨基酸洁面乳 120g', sub: '弱酸性配方 · 绵密泡沫 · 敏感肌可用',
      brand: '清润', cat: 'c5', subcat: '护肤清洁', price: 79, origin: 99, rating: 4.6, reviews: 1890, sales: 13600, stock: 410,
      img: 'skincare', tags: ['氨基酸表活', '弱酸性', '温和清洁'], badge: '热卖', createdAt: '2026-05-20', status: 'ON', weight: 90,
      reasons: ['HOT_GLOBAL', 'SIMILAR_BEHAVIOR'], desc: '洗得干净，也不紧绷。采用氨基酸表活体系，pH 值约 5.5，贴近皮肤天然酸碱度。\n轻轻揉搓就有绵密泡沫，日常防晒和淡妆都能洗净，敏感肌也可安心使用。',
      attrs: [['净含量', '120g'], ['适用肤质', '所有肤质 / 敏感肌'], ['表活体系', '氨基酸表活'], ['pH 值', '5.5 ± 0.5'], ['香型', '淡雅白茶香'], ['保质期', '36 个月']]
    },
    {
      id: 'p12', name: '每日坚果 30 袋装', sub: '6 种坚果果干 · 低温烘焙 · 独立锁鲜',
      brand: '轻食记', cat: 'c6', subcat: '休闲零食', price: 89, origin: 119, rating: 4.5, reviews: 2640, sales: 17600, stock: 520,
      img: 'snack', tags: ['6 种配比', '独立包装', '低温烘焙'], badge: '', createdAt: '2026-03-15', status: 'ON', weight: 94,
      reasons: ['HOT_GLOBAL', 'CART_COOCCUR'], desc: '每天一小袋，刚刚好的满足感。\n腰果、巴旦木、核桃仁、榛子、蔓越莓干、蓝莓干六种配比，低温烘焙保留坚果原香，不额外添加香精。\n每袋 25g，共 30 袋，办公室抽屉里常备一盒。',
      attrs: [['净含量', '750g（25g × 30 袋）'], ['配料', '腰果、巴旦木、核桃仁、榛子、蔓越莓干、蓝莓干'], ['工艺', '低温烘焙'], ['保质期', '180 天'], ['储存', '阴凉干燥处避光保存'], ['产地', '安徽合肥']]
    },
    {
      id: 'p13', name: '云朵 加厚珊瑚绒毯', sub: '双面加厚 · 亲肤不掉毛 · 午睡 / 沙发毯',
      brand: '云朵', cat: 'c3', subcat: '床品家纺', price: 159, origin: 199, rating: 4.6, reviews: 870, sales: 4900, stock: 88,
      img: 'blanket', tags: ['双面加厚', '亲肤不掉毛', '150×200cm'], badge: '', createdAt: '2026-10-08', status: 'ON', weight: 72,
      reasons: ['PREFERENCE_CATEGORY', 'HOT_CATEGORY'], desc: '冬天客厅沙发上的那一团温暖。\n双面加厚珊瑚绒，绒毛细腻蓬松，贴肤不扎；四边做了包边处理，洗后不易变形。\n150×200cm 尺寸，午睡盖腿、沙发追剧都够用。',
      attrs: [['尺寸', '150 × 200cm'], ['面料', '聚酯纤维（珊瑚绒）'], ['克重', '约 520g/㎡'], ['颜色', '奶白 / 雾青 / 浅灰蓝'], ['洗涤', '30℃ 以下机洗轻柔'], ['重量', '约 1.1kg']]
    },
    {
      id: 'p14', name: '折叠 布艺收纳箱 45L', sub: '可折叠 · 双开拉链 · 带提手更省力',
      brand: '简居', cat: 'c3', subcat: '收纳整理', price: 69, origin: 89, rating: 4.5, reviews: 760, sales: 6200, stock: 230,
      img: 'storage', tags: ['45L 大容量', '可折叠', '双开拉链'], badge: '', createdAt: '2026-08-11', status: 'ON', weight: 80,
      reasons: ['CART_COOCCUR', 'SIMILAR_BEHAVIOR'], desc: '换季衣物、被子、零碎杂物的好去处。\n45L 大容量搭配双开拉链，取放不用翻箱倒柜；不用时可完全折叠，收进柜子只占一本书的空间。',
      attrs: [['容量', '45L'], ['尺寸', '50 × 40 × 30 cm'], ['材质', '棉麻混纺 + 防水内衬'], ['颜色', '浅米灰 / 雾青'], ['承重', '约 15kg'], ['特点', '可折叠 / 可水洗']]
    },
    {
      id: 'p15', name: '《设计中的设计》精装版', sub: '原研哉 著 · 设计通识读本 · 附阅读书签',
      brand: '拾光书社', cat: 'c3', subcat: '图书玩具', price: 68, origin: 88, rating: 4.8, reviews: 1420, sales: 5600, stock: 110,
      img: 'book', tags: ['精装版', '设计通识', '附赠书签'], badge: '', createdAt: '2026-02-18', status: 'ON', weight: 66,
      reasons: ['CONTENT_SIMILAR', 'PREFERENCE_CATEGORY'], desc: '一本关于“日常之美”的设计随笔。\n从无印良品到长野冬奥会节目册，原研哉用平实的语言讲述设计如何回到生活本身。\n精装小开本，通勤路上也方便翻阅。',
      attrs: [['作者', '[日] 原研哉'], ['译者', '朱锷'], ['装帧', '精装 / 272 页'], ['开本', '32 开'], ['出版社', '山东人民出版社'], ['版次', '2026 年修订版']]
    },
    {
      id: 'p16', name: '解压 木质积木八音盒', sub: '榉木打磨 · 免电池机芯 · 可拼装',
      brand: '木言', cat: 'c3', subcat: '图书玩具', price: 139, origin: 179, rating: 4.7, reviews: 436, sales: 2700, stock: 64,
      img: 'toy', tags: ['榉木材质', '可拼装', '免电池'], badge: '新品', createdAt: '2026-11-20', status: 'ON', weight: 58,
      reasons: ['NEW_EXPLORE', 'CONTENT_SIMILAR'], desc: '拧动发条，把一小段旋律送给认真生活的人。\n德国榉木整料打磨，边角圆润；免电池机械机芯，旋转底部发条即可播放约 2 分 30 秒的曲子。',
      attrs: [['材质', '德国榉木'], ['尺寸', '110 × 80 × 120 mm'], ['机芯', '机械发条（免电池）'], ['曲目', '《天空之城》片段'], ['适龄', '14 岁以上 / 摆件'], ['包装', '礼盒装']]
    },
    {
      id: 'p17', name: '可调节 哑铃套装 5kg × 2', sub: '包胶防滑 · 快速调节 · 家用健身入门',
      brand: '劲能', cat: 'c7', subcat: '健身器材', price: 239, origin: 299, rating: 4.6, reviews: 658, sales: 4200, stock: 92,
      img: 'dumbbell', tags: ['5kg × 2', '包胶防滑', '快速调节'], badge: '', createdAt: '2026-09-25', status: 'ON', weight: 76,
      reasons: ['PREFERENCE_CATEGORY', 'HOT_CATEGORY'], desc: '在家就能完成的力量训练入门装备。\n六角包胶设计，放在地上不打滚、不伤地板；每只可在 2.5kg 与 5kg 之间快速切换，适合新手循序渐进。',
      attrs: [['单只重量', '2.5kg / 5kg 可调'], ['数量', '2 只装'], ['材质', '铸铁 + 环保包胶'], ['握把', '滚花防滑手柄'], ['总重', '约 10kg'], ['适用', '居家力量训练 / 塑形']]
    },
    {
      id: 'p18', name: '逐风 轻弹缓震跑鞋', sub: '回弹中底 · 透气飞织鞋面 · 日常慢跑',
      brand: '逐风', cat: 'c7', subcat: '运动鞋服', price: 399, origin: 499, rating: 4.7, reviews: 1024, sales: 6100, stock: 130,
      img: 'shoe', tags: ['缓震中底', '飞织透气', '轻量 245g'], badge: '', createdAt: '2026-10-30', status: 'ON', weight: 79,
      reasons: ['HOT_CATEGORY', 'SIMILAR_BEHAVIOR'], desc: '为 3–8 公里日常慢跑打造。\n超临界发泡中底回弹率约 72%，落地柔和、蹬伸不泄力；一体飞织鞋面透气包裹，夏天跑步也不闷脚。',
      attrs: [['尺码', '36 – 45 码'], ['鞋面', '工程飞织'], ['中底', '超临界发泡'], ['单只重量', '约 245g（42 码）'], ['适用场景', '日常慢跑 / 通勤'], ['颜色', '曜石黑 / 雾白 / 青岚']]
    },
    {
      id: 'p19', name: '城市 轻量通勤双肩包 18L', sub: '防泼水面料 · 16 英寸电脑仓 · 减压肩带',
      brand: '行野', cat: 'c8', subcat: '双肩包', price: 229, origin: 289, rating: 4.7, reviews: 880, sales: 5400, stock: 105,
      img: 'bag', tags: ['18L 容量', '防泼水', '电脑独立仓'], badge: '', createdAt: '2026-09-10', status: 'ON', weight: 77,
      reasons: ['PREFERENCE_CATEGORY', 'CONTENT_SIMILAR'], desc: '从地铁到办公室，一只包刚刚好。\n18L 容量配独立 16 英寸电脑仓，前仓多层收纳让充电器、雨伞、水杯各归其位；面料做防泼水处理，小雨天也从容。',
      attrs: [['容量', '18L'], ['尺寸', '44 × 30 × 15 cm'], ['重量', '约 680g'], ['面料', '防泼水尼龙'], ['电脑仓', '最大 16 英寸'], ['颜色', '雾青 / 岩灰 / 浅卡其']]
    },
    {
      id: 'p20', name: '冷萃 玻璃随行杯 450ml', sub: '高硼硅玻璃 · 茶漏设计 · 防烫硅胶套',
      brand: '素白', cat: 'c4', subcat: '水杯餐具', price: 99, origin: 129, rating: 4.4, reviews: 392, sales: 2300, stock: 0,
      img: 'bottle', tags: ['高硼硅玻璃', '带茶漏', '450ml'], badge: '', createdAt: '2026-06-28', status: 'OFF', weight: 56,
      reasons: ['CART_COOCCUR', 'CONTENT_SIMILAR'], desc: '看得见茶叶舒展的冷萃杯。高硼硅玻璃耐冷耐热，自带可拆卸茶漏，冷萃茶和果饮都合适。',
      attrs: [['容量', '450ml'], ['材质', '高硼硅玻璃'], ['配件', '不锈钢茶漏 / 硅胶杯套'], ['耐温', '-20℃ – 120℃'], ['状态', '当前暂时缺货']]
    },
    {
      id: 'p21', name: '舒缓 玻尿酸保湿面霜 50g', sub: '多重玻尿酸 · 轻盈不黏腻 · 换季维稳',
      brand: '清润', cat: 'c5', subcat: '护肤清洁', price: 149, origin: 189, rating: 4.6, reviews: 1120, sales: 7800, stock: 210,
      img: 'skincare', tags: ['多重玻尿酸', '轻盈质地', '敏感肌可用'], badge: '', createdAt: '2026-11-05', status: 'ON', weight: 68,
      reasons: ['PREFERENCE_CATEGORY', 'HOT_CATEGORY'], desc: '换季时皮肤的第一道保护。\n三重分子量玻尿酸搭配神经酰胺，补水同时帮助锁水；乳霜质地清爽好推开，上脸不黏腻。',
      attrs: [['净含量', '50g'], ['核心成分', '三重玻尿酸 / 神经酰胺'], ['适用肤质', '干性 / 混合性 / 敏感肌'], ['质地', '轻盈乳霜'], ['使用时段', '早晚皆可'], ['保质期', '36 个月']]
    },
    {
      id: 'p22', name: '声浪 便携户外音箱', sub: 'IPX7 防水 · 挂绳设计 · 18 小时续航',
      brand: '栖木', cat: 'c1', subcat: '耳机音响', price: 259, origin: 329, rating: 4.5, reviews: 546, sales: 3300, stock: 118,
      img: 'speaker', tags: ['IPX7 防水', '18h 续航', '便携挂绳'], badge: '', createdAt: '2026-12-08', status: 'ON', weight: 62,
      reasons: ['NEW_EXPLORE', 'CONTENT_SIMILAR'], desc: '周末露营、浴室歌单都能带上它。IPX7 级防水，不小心掉进水里也不怕；18 小时续航，从下午茶放到夜晚篝火。',
      attrs: [['型号', 'QM-P1'], ['防水等级', 'IPX7'], ['输出功率', '20W'], ['续航', '约 18 小时'], ['连接', '蓝牙 5.3 / TWS 串联'], ['重量', '约 480g']]
    },
    {
      id: 'p23', name: '轻语 无线便携键盘', sub: '超薄 9mm · 剪刀脚结构 · 多系统兼容',
      brand: '简轴', cat: 'c2', subcat: '键盘鼠标', price: 159, origin: 199, rating: 4.4, reviews: 418, sales: 2900, stock: 150,
      img: 'keyboard', tags: ['超薄便携', '剪刀脚', '三系统'], badge: '', createdAt: '2026-08-05', status: 'ON', weight: 64,
      reasons: ['CART_COOCCUR', 'SIMILAR_BEHAVIOR'], desc: '装进电脑包就能走的轻巧键盘。9mm 超薄机身搭配剪刀脚结构，键程短、回弹干脆；一键切换 Windows / macOS / iPadOS。',
      attrs: [['型号', 'JZ-Lite'], ['厚度', '9mm'], ['结构', '剪刀脚'], ['连接', '蓝牙 5.1（3 设备）'], ['续航', '约 3 个月'], ['兼容', 'Windows / macOS / iPadOS / Android']]
    },
    {
      id: 'p24', name: '极简 石英皮带手表', sub: '日本石英机芯 · 真皮表带 · 30m 生活防水',
      brand: '拾光', cat: 'c8', subcat: '配饰', price: 459, origin: 599, rating: 4.6, reviews: 372, sales: 2100, stock: 70,
      img: 'watch', tags: ['石英机芯', '真皮表带', '极简表盘'], badge: '', createdAt: '2026-10-16', status: 'ON', weight: 61,
      reasons: ['CONTENT_SIMILAR', 'PREFERENCE_CATEGORY'], desc: '一块什么衣服都能搭的手表。38mm 极简表盘，银色拉丝表壳配头层牛皮表带，通勤与休闲都自然得体。',
      attrs: [['表盘直径', '38mm'], ['机芯', '日本石英机芯'], ['表镜', '矿物强化玻璃'], ['表带', '头层牛皮（20mm 快拆）'], ['防水', '30 米生活防水'], ['续航', '电池约 2 年']]
    }
  ];

  /* ---------- 当前登录用户 ---------- */
  M.user = {
    name: '林小满', nick: '小满', avatarText: '满', level: '银卡会员', points: 2680, coupons: 3,
    phone: '138****6621', email: 'xiaoman@example.com', gender: '女', birthday: '1998-06-12',
    bio: '喜欢把家布置得舒服一点。', joined: '2025-03-18',
    prefCats: ['c3', 'c4', 'c1'],
    prefPrices: ['100-300', '300-500'],
    prefBrands: ['云听', '栖木', '素白', '暮光'],
    prefTimes: ['工作日 20:00–23:00', '周末全天'],
    settings: { personal: true, newExplore: true, emailNotice: false }
  };

  M.addresses = [
    { id: 'a1', name: '林小满', phone: '138****6621', region: '浙江省 杭州市 西湖区', detail: '文三路 478 号拾光大厦 2 幢 602 室', isDefault: true, tag: '家' },
    { id: 'a2', name: '林小满', phone: '138****6621', region: '上海市 徐汇区', detail: '漕溪北路 88 号创意园 A 座 1203', isDefault: false, tag: '公司' },
    { id: 'a3', name: '林先生', phone: '139****2088', region: '江苏省 南京市 鼓楼区', detail: '中山北路 105 号 3 单元 501 室', isDefault: false, tag: '家人' }
  ];

  /* ---------- 商品评价 ---------- */
  M.productReviews = {
    p01: [
      { id: 'r1', user: '陈**', avatar: '陈', color: 'brand', rating: 5, date: '2026-12-10', spec: '雾青 / 标准版', text: '降噪效果超出预期，地铁上开深度降噪几乎听不到报站声，耳罩很软戴两个小时也不夹头。', imgs: ['headphone'], likes: 36 },
      { id: 'r2', user: '阿泽', avatar: '泽', color: 'sky', rating: 5, date: '2026-12-03', spec: '奶白 / 标准版', text: '双设备切换很顺滑，电脑开会时手机来电可以直接切过去，续航一周充一次。', imgs: [], likes: 18 },
      { id: 'r3', user: 'Momo', avatar: 'M', color: 'rose', rating: 4, date: '2026-11-26', spec: '雾青 / 标准版', text: '音质在这个价位很均衡，夏天户外戴久了稍微有点闷，室内使用完全没问题。', imgs: [], likes: 9 }
    ],
    p07: [
      { id: 'r4', user: '半糖', avatar: '糖', color: 'yellow', rating: 5, date: '2026-12-12', spec: '雾白 / 插电款', text: '灯光很柔和，晚上看书两个小时眼睛不酸，旋钮调亮度的手感也很好。', imgs: ['lamp'], likes: 21 },
      { id: 'r5', user: '山月', avatar: '山', color: 'green', rating: 5, date: '2026-12-06', spec: '雾青 / 插电款', text: '折叠后放在床头当小夜灯刚好，暖光很治愈。', imgs: [], likes: 7 }
    ]
  };

  /* ---------- 订单 ---------- */
  M.orderStatus = {
    PENDING_PAYMENT: { label: '待支付', cls: 'badge--yellow', hero: 'yellow', icon: 'clock' },
    PAID: { label: '待发货', cls: 'badge--sky', hero: 'sky', icon: 'package' },
    SHIPPED: { label: '待收货', cls: 'badge--brand', hero: 'brand', icon: 'truck' },
    COMPLETED: { label: '已完成', cls: 'badge--green', hero: 'green', icon: 'check-circle' },
    CANCELLED: { label: '已取消', cls: 'badge--gray', hero: 'gray', icon: 'x-circle' }
  };

  M.orders = [
    {
      id: 'o1', no: 'SO202612190001', status: 'PENDING_PAYMENT', createdAt: '2026-12-19 09:12', payMethod: '',
      items: [{ id: 'p07', qty: 1, price: 189 }, { id: 'p08', qty: 2, price: 59 }], freight: 0, discount: 10,
      address: { name: '林小满', phone: '138****6621', region: '浙江省 杭州市 西湖区', detail: '文三路 478 号拾光大厦 2 幢 602 室' },
      remark: '工作日白天送达即可，谢谢。', ship: null,
      timeline: [{ title: '提交订单', time: '2026-12-19 09:12', desc: '订单已创建，请在 30 分钟内完成支付', state: 'active' }]
    },
    {
      id: 'o2', no: 'SO202612180042', status: 'PAID', createdAt: '2026-12-18 21:40', payMethod: '微信支付',
      items: [{ id: 'p01', qty: 1, price: 699 }, { id: 'p05', qty: 1, price: 89 }], freight: 0, discount: 20,
      address: { name: '林小满', phone: '138****6621', region: '浙江省 杭州市 西湖区', detail: '文三路 478 号拾光大厦 2 幢 602 室' },
      remark: '', ship: null, paidAt: '2026-12-18 21:42',
      timeline: [
        { title: '提交订单', time: '2026-12-18 21:40', desc: '订单已创建', state: 'done' },
        { title: '支付成功', time: '2026-12-18 21:42', desc: '微信支付 ¥768.00', state: 'done' },
        { title: '仓库备货中', time: '2026-12-19 08:30', desc: '预计 24 小时内发出', state: 'active' },
        { title: '商品出库', time: '—', desc: '等待发货', state: '' },
        { title: '确认收货', time: '—', desc: '等待签收', state: '' }
      ]
    },
    {
      id: 'o3', no: 'SO202612170118', status: 'SHIPPED', createdAt: '2026-12-17 14:05', payMethod: '支付宝',
      items: [{ id: 'p03', qty: 1, price: 899 }, { id: 'p10', qty: 1, price: 168 }], freight: 0, discount: 30,
      address: { name: '林小满', phone: '138****6621', region: '上海市 徐汇区', detail: '漕溪北路 88 号创意园 A 座 1203' },
      remark: '请放前台快递架。', paidAt: '2026-12-17 14:06',
      ship: { company: '顺丰速运', no: 'SF1388826612094', info: '12-18 09:20 已到达上海徐汇集散中心；12-19 07:45 派送中，快递员 王师傅 138****5520' },
      timeline: [
        { title: '提交订单', time: '2026-12-17 14:05', desc: '订单已创建', state: 'done' },
        { title: '支付成功', time: '2026-12-17 14:06', desc: '支付宝 ¥1,037.00', state: 'done' },
        { title: '商品出库', time: '2026-12-17 20:10', desc: '已交付顺丰速运', state: 'done' },
        { title: '运输中', time: '2026-12-19 07:45', desc: '派送中，预计今日送达', state: 'active' },
        { title: '确认收货', time: '—', desc: '等待签收', state: '' }
      ]
    },
    {
      id: 'o4', no: 'SO202612120076', status: 'COMPLETED', createdAt: '2026-12-12 10:22', payMethod: '微信支付',
      items: [{ id: 'p19', qty: 1, price: 229 }, { id: 'p20', qty: 1, price: 99 }, { id: 'p12', qty: 1, price: 89 }], freight: 0, discount: 15,
      address: { name: '林小满', phone: '138****6621', region: '浙江省 杭州市 西湖区', detail: '文三路 478 号拾光大厦 2 幢 602 室' },
      remark: '', paidAt: '2026-12-12 10:23', finishedAt: '2026-12-15 18:06',
      ship: { company: '中通快递', no: 'ZT772011889623', info: '12-15 18:06 已签收，签收人：本人' },
      timeline: [
        { title: '提交订单', time: '2026-12-12 10:22', desc: '订单已创建', state: 'done' },
        { title: '支付成功', time: '2026-12-12 10:23', desc: '微信支付 ¥402.00', state: 'done' },
        { title: '商品出库', time: '2026-12-12 19:40', desc: '已交付中通快递', state: 'done' },
        { title: '运输中', time: '2026-12-15 09:12', desc: '派送中', state: 'done' },
        { title: '确认收货', time: '2026-12-15 18:06', desc: '感谢您的购买，期待再次光临', state: 'done' }
      ]
    },
    {
      id: 'o5', no: 'SO202612150033', status: 'CANCELLED', createdAt: '2026-12-15 18:30', payMethod: '',
      items: [{ id: 'p04', qty: 1, price: 369 }], freight: 0, discount: 0,
      address: { name: '林小满', phone: '138****6621', region: '浙江省 杭州市 西湖区', detail: '文三路 478 号拾光大厦 2 幢 602 室' },
      remark: '', ship: null, cancelReason: '超时未支付，系统自动取消',
      timeline: [
        { title: '提交订单', time: '2026-12-15 18:30', desc: '订单已创建', state: 'done' },
        { title: '订单取消', time: '2026-12-15 19:00', desc: '超时未支付，系统自动取消', state: 'active' }
      ]
    },
    {
      id: 'o6', no: 'SO202612080011', status: 'COMPLETED', createdAt: '2026-12-08 09:16', payMethod: '支付宝',
      items: [{ id: 'p13', qty: 1, price: 159 }, { id: 'p14', qty: 1, price: 69 }], freight: 8, discount: 0,
      address: { name: '林先生', phone: '139****2088', region: '江苏省 南京市 鼓楼区', detail: '中山北路 105 号 3 单元 501 室' },
      remark: '送到家里，老人收货。', paidAt: '2026-12-08 09:17', finishedAt: '2026-12-11 16:22',
      ship: { company: '圆通速递', no: 'YT889201776330', info: '12-11 16:22 已签收，签收人：家人代收' },
      timeline: [
        { title: '提交订单', time: '2026-12-08 09:16', desc: '订单已创建', state: 'done' },
        { title: '支付成功', time: '2026-12-08 09:17', desc: '支付宝 ¥236.00', state: 'done' },
        { title: '商品出库', time: '2026-12-08 17:30', desc: '已交付圆通速递', state: 'done' },
        { title: '确认收货', time: '2026-12-11 16:22', desc: '家人代收，订单完成', state: 'done' }
      ]
    }
  ];

  /* ---------- 用户评价 ---------- */
  M.myReviews = {
    pending: [
      { orderId: 'o4', productId: 'p19', date: '2026-12-15', spec: '雾青 / 18L' },
      { orderId: 'o4', productId: 'p20', date: '2026-12-15', spec: '透明 / 450ml' }
    ],
    done: [
      { id: 'mr1', productId: 'p01', rating: 5, date: '2026-12-19', spec: '雾青 / 标准版', text: '戴着写代码一整个下午都很安静，降噪开关一开，办公室的键盘声几乎消失了。续航也扎实。', imgs: ['headphone'], anonymous: false, likes: 12, status: '已展示', reply: '感谢小满的分享，愿每一次专注都有好音乐相伴。' },
      { id: 'mr2', productId: 'p12', rating: 4, date: '2026-12-14', spec: '30 袋装', text: '坚果新鲜，每天一袋刚好当下午茶，就是蔓越莓干稍微有点多。', imgs: [], anonymous: true, likes: 3, status: '已展示', reply: '' },
      { id: 'mr3', productId: 'p10', rating: 5, date: '2026-12-11', spec: '150g 礼盒', text: '送给爸爸的，他说豆香很正，小罐装出门带着也方便。', imgs: ['tea'], anonymous: false, likes: 20, status: '已展示', reply: '' }
    ]
  };

  /* ---------- 工单 ---------- */
  M.ticketStatus = {
    OPEN: { label: '待处理', cls: 'badge--yellow', icon: 'clock' },
    IN_PROGRESS: { label: '处理中', cls: 'badge--sky', icon: 'loader' },
    RESOLVED: { label: '已解决', cls: 'badge--green', icon: 'check-circle' },
    CLOSED: { label: '已关闭', cls: 'badge--gray', icon: 'lock' }
  };
  M.ticketTypes = ['售后换货', '退货退款', '物流查询', '发票问题', '优惠券问题', '账号问题', '其他'];
  M.ticketPriority = {
    HIGH: { label: '高优先级', cls: 'badge--rose' },
    NORMAL: { label: '普通', cls: 'badge--gray' },
    LOW: { label: '低', cls: 'badge--gray' }
  };

  M.tickets = [
    {
      id: 't1', no: 'TK-20261218-004', subject: '降噪耳机右耳偶发断连，申请换货', type: '售后换货', status: 'IN_PROGRESS', priority: 'HIGH',
      createdAt: '2026-12-18 20:15', updatedAt: '2026-12-19 09:05', orderNo: 'SO202612180042', productId: 'p01', fromAI: true,
      desc: '耳机使用约 20 分钟后右耳会出现约 1 秒的断连，重新放回充电盒可恢复，希望更换新机。',
      snapshot: 'AI 会话摘要（12-18 20:10）：用户反馈「云听 Pro 头戴耳机右耳偶发断连」。\nAI 已确认：订单 SO202612180042 已签收 1 天，处于 15 天换货期内；已指导用户完成重置配对，问题仍偶发。\n引用知识：《商品保修与维修服务》v1、《退换货政策》v3。',
      messages: [
        { from: 'user', name: '林小满', time: '2026-12-18 20:15', text: '你好，我昨天收到的云听 Pro 耳机，用一会儿右耳就会断连，重置过了还是有这个问题，想申请换货。' },
        { from: 'admin', name: '客服专员 · 小禾', time: '2026-12-18 20:26', text: '小满您好，很抱歉给您带来困扰。已经看到您上传的订单信息，该订单签收未满 15 天，符合换货条件。\n麻烦确认一下：耳机外观是否完好、包装和配件是否齐全？' },
        { from: 'user', name: '林小满', time: '2026-12-18 20:31', text: '外观没问题的，盒子、数据线和收纳袋都在。' },
        { from: 'admin', name: '客服专员 · 小禾', time: '2026-12-19 09:05', text: '好的，已为您登记换货申请。请按短信里的地址寄回，仓库签收后会在 48 小时内为您发出新机。运费由我们承担，寄出后把单号回复在这里即可。' }
      ]
    },
    {
      id: 't2', no: 'TK-20261218-002', subject: '订单物流三天没有更新', type: '物流查询', status: 'RESOLVED', priority: 'NORMAL',
      createdAt: '2026-12-18 10:02', updatedAt: '2026-12-18 11:20', orderNo: 'SO202612170118', productId: 'p03', fromAI: true,
      desc: '包裹显示已到达上海徐汇集散中心后三天没有更新，想确认是否丢件。',
      snapshot: 'AI 会话摘要（12-18 09:58）：用户询问订单 SO202612170118 物流停滞。\nAI 已查询物流轨迹并引用《发货与物流时效说明》v4：大促期间集散中心可能滞留 1–2 天。',
      messages: [
        { from: 'user', name: '林小满', time: '2026-12-18 10:02', text: '我的包裹到上海徐汇集散中心之后就没动静了，是不是丢件了？' },
        { from: 'admin', name: '客服专员 · 小禾', time: '2026-12-18 10:40', text: '已经帮您联系顺丰核实，包裹在大促集散中心正常排队，没有丢件，预计 12-19 送达，请您留意派件电话。' },
        { from: 'user', name: '林小满', time: '2026-12-18 11:18', text: '好的，看到今天早上已经派送了，谢谢！' }
      ]
    },
    {
      id: 't3', no: 'TK-20261219-001', subject: '发票抬头填写错误，能否重新开具', type: '发票问题', status: 'OPEN', priority: 'NORMAL',
      createdAt: '2026-12-19 08:36', updatedAt: '2026-12-19 08:36', orderNo: 'SO202612120076', productId: 'p19', fromAI: true,
      desc: '订单 SO202612120076 的电子发票抬头少写了“有限公司”四个字，需要作废重开。',
      snapshot: 'AI 会话摘要（12-19 08:30）：用户反馈电子发票抬头有误，需要重开。\nAI 已引用《发票开具说明》v2：订单完成后 30 天内可申请换开一次，需提供正确抬头与税号。',
      messages: [
        { from: 'user', name: '林小满', time: '2026-12-19 08:36', text: '你好，我之前订单开的电子发票抬头少写了几个字，麻烦帮我重新开一张，正确抬头和税号我发在这里：杭州拾光工作室有限公司，税号 91330106MA2XXXXX7Q。' }
      ]
    },
    {
      id: 't4', no: 'TK-20261210-009', subject: '满减优惠券下单时没有抵扣', type: '优惠券问题', status: 'CLOSED', priority: 'LOW',
      createdAt: '2026-12-10 21:14', updatedAt: '2026-12-11 10:02', orderNo: 'SO202612080011', productId: 'p13', fromAI: false,
      desc: '使用满 200 减 20 的券下单，结算页没有显示优惠。',
      snapshot: '',
      messages: [
        { from: 'user', name: '林小满', time: '2026-12-10 21:14', text: '我有一张满 200 减 20 的券，下单的时候没有抵扣成功。' },
        { from: 'admin', name: '客服专员 · 阿澈', time: '2026-12-10 21:30', text: '经核实，该券适用范围为自营商品，订单中的床品属于第三方商家商品，因此未触发抵扣。已为您补发一张无门槛 10 元券，可在“我的-优惠券”中查看。' },
        { from: 'user', name: '林小满', time: '2026-12-11 09:50', text: '收到啦，谢谢！可以关闭工单了。' }
      ]
    }
  ];

  /* ---------- AI 智能客服会话 ---------- */
  M.sessions = [
    {
      id: 's1', title: '小户型客厅阅读灯推荐', createdAt: '2026-12-19 09:20', updatedAt: '09:26', unread: 0, active: true,
      messages: [
        {
          role: 'user', time: '09:20', text: '想给小户型客厅选一盏不刺眼的阅读灯，预算 200 以内，最好能兼顾床头用。'
        },
        {
          role: 'ai', time: '09:21', model: '拾光推荐引擎 · Mock', feedback: '',
          tools: [
            { name: 'understand_intent', state: 'done', ms: 180 },
            { name: 'retrieve_preferences', state: 'done', ms: 220 },
            { name: 'search_products', state: 'done', ms: 410 },
            { name: 'filter_by_budget', state: 'done', ms: 150 }
          ],
          text: '<p>按照你的需求（<strong>预算 200 元以内、主阅读辅床头、光线柔和</strong>），我筛出了 2 款适合小户型的灯具，并在下面附上了推荐理由：</p>',
          products: [{ id: 'p07', reasonCode: 'AI_FILTER' }, { id: 'p14', reasonCode: 'CART_COOCCUR' }],
          citations: [{ n: 1, title: '护眼台灯选购指南', doc: 'k9' }, { n: 2, title: '退换货政策', doc: 'k1' }],
          draft: null,
          moreText: '<p>其中 <strong>暮光 护眼阅读台灯</strong> 国 AA 级照度、旋钮无极调光，折叠后还能当床头氛围灯，正好符合你的两个场景。<span class="cite-ref">1</span> 如果后续对亮度或色温不满意，签收 7 天内支持无理由退货。<span class="cite-ref">2</span></p>'
        },
        {
          role: 'user', time: '09:24', text: '台灯的旋钮耐用吗？如果用了两周出现频闪，能换新的吗？'
        },
        {
          role: 'ai', time: '09:25', model: '拾光推荐引擎 · Mock', feedback: '',
          tools: [
            { name: 'search_knowledge', state: 'done', ms: 360 },
            { name: 'check_warranty_policy', state: 'done', ms: 190 }
          ],
          text: '<p>旋钮为金属阻尼编码器，正常使用下寿命约 3 万次旋转。<span class="cite-ref">1</span></p><p>关于频闪：台灯支持 <strong>15 天质量问题换货</strong>，若使用两周内出现非人为频闪，可以申请换新；运费由平台承担。<span class="cite-ref">2</span></p><p>如果你希望现在就为可能的售后问题备一个记录，我可以帮你生成一张<strong>工单草稿</strong>，你确认后才会正式提交：</p>',
          products: [],
          citations: [{ n: 1, title: '护眼台灯选购指南', doc: 'k9' }, { n: 2, title: '商品保修与维修服务', doc: 'k6' }],
          draft: { subject: '护眼台灯旋钮手感异常，咨询换货', type: '售后换货', description: '购买的暮光护眼台灯（订单待补充）旋钮转动时有轻微卡顿感，想确认是否需要寄回检测；若使用两周内出现频闪，申请按 15 天质量问题换货处理。', orderNo: '', submitted: false, ticketNo: '' }
        }
      ]
    },
    {
      id: 's2', title: '云听 Pro 与 Air 怎么选', createdAt: '2026-12-16 21:08', updatedAt: '21:14', unread: 0,
      messages: [
        { role: 'user', time: '21:08', text: '平时主要在地铁和办公室用，云听 Pro 和云听 Air 哪个更适合我？' },
        {
          role: 'ai', time: '21:09', model: '拾光推荐引擎 · Mock', feedback: 'up',
          tools: [{ name: 'search_products', state: 'done', ms: 380 }, { name: 'compare_attributes', state: 'done', ms: 210 }],
          text: '<p>两款定位不同：<strong>云听 Pro</strong> 主打 48dB 主动降噪和 40 小时续航，更适合地铁通勤；<strong>云听 Air</strong> 只有 188g 更轻，带通透模式，更适合长时间网课或办公室佩戴。<span class="cite-ref">1</span></p><p>结合你经常通勤的场景，我更推荐 <strong>云听 Pro</strong>。</p>',
          products: [{ id: 'p01', reasonCode: 'AI_FILTER' }, { id: 'p06', reasonCode: 'CONTENT_SIMILAR' }],
          citations: [{ n: 1, title: '耳机类商品常见问题', doc: 'k8' }], draft: null
        }
      ]
    },
    {
      id: 's3', title: '订单 SO202612170118 物流到哪了', createdAt: '2026-12-18 09:58', updatedAt: '10:01', unread: 0,
      messages: [
        { role: 'user', time: '09:58', text: '帮我查一下订单 SO202612170118 的物流，好几天没更新了。' },
        {
          role: 'ai', time: '09:59', model: '拾光推荐引擎 · Mock', feedback: '',
          tools: [{ name: 'query_order', state: 'done', ms: 260 }, { name: 'query_logistics', state: 'done', ms: 420 }, { name: 'search_knowledge', state: 'done', ms: 300 }],
          text: '<p>订单 <strong>SO202612180118</strong> 已由顺丰速运承运，最新轨迹为 12-19 07:45「派送中」，预计今日送达。<span class="cite-ref">1</span></p><p>如果今天 20:00 前仍未收到，可以直接回复“转人工”，我会把物流情况同步给客服同事。</p>',
          products: [], citations: [{ n: 1, title: '发货与物流时效说明', doc: 'k3' }], draft: null
        }
      ]
    }
  ];

  M.aiSuggestions = ['200 元以内适合送朋友的礼物', '降噪耳机怎么选', '退换货流程是什么', '帮我查订单物流', '转人工客服'];

  /* ---------- 知识库文档 ---------- */
  M.kbDocs = [
    {
      id: 'k1', name: '退换货政策', cat: '售后政策', type: '政策文件', icon: 'file-text', color: 'brand', version: 'v3', chunks: 18, status: 'PUBLISHED', updated: '2026-12-16 10:24', owner: '运营组 · 陈默', hits: 1286, size: '4.2 KB',
      content: '一、七天无理由退货\n自签收次日起 7 天内，商品完好、配件齐全且不影响二次销售的，可申请无理由退货。定制类、贴身类及已拆封的食品类商品不适用。\n\n二、十五天质量问题换货\n自签收次日起 15 天内出现非人为性能故障的，可选择换货或维修。运费由平台承担，用户先行垫付的凭快递单报销。\n\n三、退款时效\n退货仓库签收后 48 小时内完成质检，质检通过后原路退款：微信/支付宝 1–3 个工作日，银行卡 3–7 个工作日。\n\n四、特殊说明\n大促期间（11.01–11.15、12.10–12.20）退货申请量较大，质检时效可能顺延 1–2 个工作日，请以工单进度为准。',
      chunksArr: [
        { no: 'k1#01', len: 168, tokens: 132, text: '一、七天无理由退货：自签收次日起 7 天内，商品完好、配件齐全且不影响二次销售的，可申请无理由退货……' },
        { no: 'k1#02', len: 142, tokens: 118, text: '二、十五天质量问题换货：自签收次日起 15 天内出现非人为性能故障的，可选择换货或维修。运费由平台承担……' },
        { no: 'k1#03', len: 151, tokens: 124, text: '三、退款时效：退货仓库签收后 48 小时内完成质检，质检通过后原路退款：微信/支付宝 1–3 个工作日……' },
        { no: 'k1#04', len: 130, tokens: 109, text: '四、特殊说明：大促期间退货申请量较大，质检时效可能顺延 1–2 个工作日，请以工单进度为准。' }
      ],
      versions: [
        { v: 'v3', status: '生效中', time: '2026-12-16 10:24', by: '陈默', note: '补充大促期间质检顺延说明', error: '' },
        { v: 'v2', status: '历史', time: '2026-09-02 15:10', by: '陈默', note: '调整退款时效表述', error: '' },
        { v: 'v1', status: '历史', time: '2026-03-11 11:40', by: '林岚', note: '初始版本', error: '' }
      ]
    },
    {
      id: 'k2', name: '七天无理由退货细则', cat: '售后政策', type: '政策文件', icon: 'file-text', color: 'brand', version: 'v2', chunks: 14, status: 'PUBLISHED', updated: '2026-11-20 16:05', owner: '运营组 · 陈默', hits: 864, size: '3.6 KB',
      content: '一、适用条件\n商品需保持原状，吊牌、说明书、赠品、包装齐全；数码类商品需无激活记录或明显使用痕迹。\n\n二、不适用情形\n1. 定制类商品；\n2. 已拆封的食品、美妆个护类商品；\n3. 在线下载或拆封的音像制品、软件类商品。\n\n三、申请方式\n在「我的订单」选择对应订单，点击「申请售后」，或通过 AI 智能客服生成工单后由人工审核。',
      chunksArr: [
        { no: 'k2#01', len: 146, tokens: 120, text: '一、适用条件：商品需保持原状，吊牌、说明书、赠品、包装齐全；数码类商品需无激活记录……' },
        { no: 'k2#02', len: 128, tokens: 104, text: '二、不适用情形：定制类商品；已拆封的食品、美妆个护类商品；在线下载或拆封的音像制品……' },
        { no: 'k2#03', len: 122, tokens: 99, text: '三、申请方式：在「我的订单」选择对应订单，点击「申请售后」……' }
      ],
      versions: [
        { v: 'v2', status: '生效中', time: '2026-11-20 16:05', by: '陈默', note: '新增不适用情形清单', error: '' },
        { v: 'v1', status: '历史', time: '2026-04-08 09:30', by: '林岚', note: '初始版本', error: '' }
      ]
    },
    {
      id: 'k3', name: '发货与物流时效说明', cat: '物流配送', type: '说明文档', icon: 'truck', color: 'sky', version: 'v4', chunks: 16, status: 'PUBLISHED', updated: '2026-12-10 09:40', owner: '履约组 · 程远', hits: 1102, size: '3.9 KB',
      content: '一、发货时效\n现货订单在支付成功后 24 小时内发出（大促期间 48 小时内）；预售商品以详情页标注时间为准。\n\n二、配送范围\n全国大陆地区包邮（偏远地区除外），默认顺丰速运/中通快递/圆通速递，暂不支持指定快递。\n\n三、物流停滞处理\n物流轨迹超过 48 小时未更新，可联系客服核实；确认丢件的订单将优先补发或全额退款。\n\n四、大促提醒\n大促期间集散中心可能滞留 1–2 天，物流预计比日常延迟 1–3 天送达。',
      chunksArr: [
        { no: 'k3#01', len: 152, tokens: 128, text: '一、发货时效：现货订单在支付成功后 24 小时内发出（大促期间 48 小时内）……' },
        { no: 'k3#02', len: 140, tokens: 115, text: '二、配送范围：全国大陆地区包邮（偏远地区除外），默认顺丰速运/中通快递/圆通速递……' },
        { no: 'k3#03', len: 134, tokens: 110, text: '三、物流停滞处理：物流轨迹超过 48 小时未更新，可联系客服核实；确认丢件优先补发……' },
        { no: 'k3#04', len: 120, tokens: 98, text: '四、大促提醒：大促期间集散中心可能滞留 1–2 天，物流预计比日常延迟 1–3 天送达。' }
      ],
      versions: [
        { v: 'v4', status: '生效中', time: '2026-12-10 09:40', by: '程远', note: '更新大促配送延迟说明', error: '' },
        { v: 'v3', status: '历史', time: '2026-10-01 14:12', by: '程远', note: '调整发货时效', error: '' },
        { v: 'v2', status: '历史', time: '2026-06-18 10:00', by: '程远', note: '补充配送范围', error: '' }
      ]
    },
    {
      id: 'k4', name: '支付方式与退款到账时间', cat: '支付退款', type: '说明文档', icon: 'credit-card', color: 'green', version: 'v2', chunks: 11, status: 'PUBLISHED', updated: '2026-10-28 11:22', owner: '财务组 · 苏晚', hits: 342, size: '2.8 KB',
      content: '支持的支付方式：微信支付、支付宝、银行卡快捷支付（演示环境为模拟支付，不会产生真实扣款）。\n退款到账时间：\n· 微信支付 / 支付宝：1–3 个工作日；\n· 银行卡：3–7 个工作日；\n· 优惠券：审核通过后即时返还至账户。',
      chunksArr: [
        { no: 'k4#01', len: 130, tokens: 107, text: '支持的支付方式：微信支付、支付宝、银行卡快捷支付（演示环境为模拟支付）……' },
        { no: 'k4#02', len: 118, tokens: 96, text: '退款到账时间：微信支付/支付宝 1–3 个工作日；银行卡 3–7 个工作日；优惠券即时返还……' }
      ],
      versions: [
        { v: 'v2', status: '生效中', time: '2026-10-28 11:22', by: '苏晚', note: '补充演示环境说明', error: '' },
        { v: 'v1', status: '历史', time: '2026-05-06 10:15', by: '苏晚', note: '初始版本', error: '' }
      ]
    },
    {
      id: 'k5', name: '会员积分与优惠券规则', cat: '会员权益', type: '规则文档', icon: 'award', color: 'yellow', version: 'v1', chunks: 13, status: 'PUBLISHED', updated: '2026-09-12 15:30', owner: '运营组 · 林岚', hits: 286, size: '3.1 KB',
      content: '一、积分获取\n实付金额每满 1 元累计 1 积分，确认收货后 24 小时内到账。\n\n二、积分使用\n100 积分可抵扣 1 元，单笔订单最高抵扣订单金额的 10%。\n\n三、优惠券叠加\n店铺优惠券与平台满减可叠加使用；同类优惠券每单限用一张，以结算页展示为准。',
      chunksArr: [
        { no: 'k5#01', len: 126, tokens: 101, text: '一、积分获取：实付金额每满 1 元累计 1 积分，确认收货后 24 小时内到账……' },
        { no: 'k5#02', len: 134, tokens: 112, text: '二、积分使用：100 积分可抵扣 1 元，单笔订单最高抵扣订单金额的 10%……' },
        { no: 'k5#03', len: 120, tokens: 97, text: '三、优惠券叠加：店铺优惠券与平台满减可叠加使用；同类优惠券每单限用一张……' }
      ],
      versions: [{ v: 'v1', status: '生效中', time: '2026-09-12 15:30', by: '林岚', note: '初始版本', error: '' }]
    },
    {
      id: 'k6', name: '商品保修与维修服务', cat: '售后政策', type: '政策文件', icon: 'shield', color: 'brand', version: 'v1', chunks: 15, status: 'PUBLISHED', updated: '2026-08-30 14:18', owner: '售后组 · 小禾', hits: 512, size: '3.4 KB',
      content: '一、保修期限\n数码影音类商品自签收之日起提供 12 个月保修；居家日用小家电类提供 12 个月保修；服饰箱包类提供 3 个月质量问题保修。\n\n二、质量问题换货\n签收后 15 天内出现非人为性能故障，可申请换新；超过 15 天且在保修期内，提供免费维修。\n\n三、非保修情形\n人为进液、摔损、私自拆修、超出使用环境要求导致的故障不在免费保修范围内。',
      chunksArr: [
        { no: 'k6#01', len: 142, tokens: 119, text: '一、保修期限：数码影音类商品自签收之日起提供 12 个月保修……' },
        { no: 'k6#02', len: 136, tokens: 113, text: '二、质量问题换货：签收后 15 天内出现非人为性能故障，可申请换新；超过 15 天提供免费维修……' },
        { no: 'k6#03', len: 128, tokens: 104, text: '三、非保修情形：人为进液、摔损、私自拆修……不在免费保修范围内。' }
      ],
      versions: [{ v: 'v1', status: '生效中', time: '2026-08-30 14:18', by: '小禾', note: '初始版本', error: '' }]
    },
    {
      id: 'k7', name: '发票开具说明', cat: '支付退款', type: '说明文档', icon: 'receipt', color: 'sky', version: 'v2', chunks: 9, status: 'PUBLISHED', updated: '2026-11-02 10:08', owner: '财务组 · 苏晚', hits: 198, size: '2.2 KB',
      content: '一、开具时间\n订单确认收货后可申请开具电子普通发票，一般 1–3 个工作日发送至预留邮箱。\n\n二、换开规则\n发票抬头或税号填写有误的，可在订单完成后 30 天内申请换开一次，需提供正确抬头与税号。\n\n三、企业抬头\n企业抬头需同时提供公司全称与纳税人识别号，个人抬头无需税号。',
      chunksArr: [
        { no: 'k7#01', len: 122, tokens: 99, text: '一、开具时间：订单确认收货后可申请开具电子普通发票，一般 1–3 个工作日发送至预留邮箱……' },
        { no: 'k7#02', len: 130, tokens: 106, text: '二、换开规则：发票抬头或税号填写有误的，可在订单完成后 30 天内申请换开一次……' }
      ],
      versions: [
        { v: 'v2', status: '生效中', time: '2026-11-02 10:08', by: '苏晚', note: '明确换开时限', error: '' },
        { v: 'v1', status: '历史', time: '2026-07-14 09:20', by: '苏晚', note: '初始版本', error: '' }
      ]
    },
    {
      id: 'k8', name: '耳机类商品常见问题', cat: '商品知识', type: 'FAQ 合集', icon: 'headphones', color: 'brand', version: 'v3', chunks: 22, status: 'PUBLISHED', updated: '2026-12-05 17:12', owner: '商品组 · 阿澈', hits: 736, size: '5.1 KB',
      content: 'Q1 头戴式耳机和入耳式耳机怎么选？\n头戴式降噪更深、佩戴更舒适，适合通勤与长时间办公；入耳式更便携，适合运动。\n\nQ2 云听 Pro 与云听 Air 的区别？\nPro 支持 48dB 主动降噪、40 小时续航、双设备连接；Air 主打 188g 轻量与通透模式，更适合网课与办公室。\n\nQ3 蓝牙连接不稳定怎么办？\n请先删除设备配对记录后重新配对；若仍偶发断连，可在「我的工单」提交售后申请。',
      chunksArr: [
        { no: 'k8#01', len: 138, tokens: 115, text: 'Q1 头戴式耳机和入耳式耳机怎么选？头戴式降噪更深、佩戴更舒适……' },
        { no: 'k8#02', len: 150, tokens: 126, text: 'Q2 云听 Pro 与云听 Air 的区别？Pro 支持 48dB 主动降噪、40 小时续航……' },
        { no: 'k8#03', len: 132, tokens: 110, text: 'Q3 蓝牙连接不稳定怎么办？请先删除设备配对记录后重新配对……' }
      ],
      versions: [
        { v: 'v3', status: '生效中', time: '2026-12-05 17:12', by: '阿澈', note: '新增 Air 对比问答', error: '' },
        { v: 'v2', status: '历史', time: '2026-09-22 11:00', by: '阿澈', note: '补充断连排查', error: '' },
        { v: 'v1', status: '历史', time: '2026-04-19 16:40', by: '阿澈', note: '初始版本', error: '' }
      ]
    },
    {
      id: 'k9', name: '推荐理由说明（前台可解释）', cat: '推荐规则', type: '规则文档', icon: 'wand', color: 'green', version: 'v1', chunks: 12, status: 'PUBLISHED', updated: '2026-12-01 09:30', owner: '算法组 · 顾言', hits: 402, size: '2.9 KB',
      content: '平台使用混合推荐策略，每条推荐都会展示可解释理由：\n· 相似行为：与你近期浏览、收藏或购买过相似商品的其他用户也喜欢；\n· 经常一起买：在历史订单中经常与当前商品一同出现；\n· 内容相似：品类、属性或标签与你偏好的商品接近；\n· 偏好品类：来自你在偏好设置中选择的品类；\n· 热销 / 新品探索 / AI 筛选：分别对应热销榜单、探索新商品与智能客服筛选结果。\n\n护眼台灯选购建议：优先选择国 AA 级照度、显色指数 Ra ≥ 90 且支持无极调光的产品；阅读时色温建议 4000K 左右，睡前可使用 2700K 暖光。',
      chunksArr: [
        { no: 'k9#01', len: 160, tokens: 134, text: '平台使用混合推荐策略，每条推荐都会展示可解释理由：相似行为、经常一起买、内容相似……' },
        { no: 'k9#02', len: 148, tokens: 122, text: '护眼台灯选购建议：优先选择国 AA 级照度、显色指数 Ra ≥ 90 且支持无极调光的产品……' }
      ],
      versions: [{ v: 'v1', status: '生效中', time: '2026-12-01 09:30', by: '顾言', note: '初始版本', error: '' }]
    },
    {
      id: 'k10', name: '价格保护与降价补差', cat: '售后政策', type: '政策文件', icon: 'tag', color: 'yellow', version: 'v1', chunks: 0, status: 'DRAFT', updated: '2026-12-18 16:45', owner: '运营组 · 陈默', hits: 0, size: '2.4 KB',
      content: '草稿内容：商品签收后 7 天内，若同一商品在平台自营渠道降价，可申请补差价一次……\n\n（本条规则尚未发布，AI 客服不会引用草稿状态的知识文档。）',
      chunksArr: [],
      versions: [{ v: 'v1', status: '草稿', time: '2026-12-18 16:45', by: '陈默', note: '新建草稿，待审核发布', error: '' }]
    },
    {
      id: 'k11', name: '预售与缺货补发规则', cat: '物流配送', type: '政策文件', icon: 'package', color: 'sky', version: 'v1', chunks: 0, status: 'DRAFT', updated: '2026-12-17 11:20', owner: '履约组 · 程远', hits: 0, size: '1.9 KB',
      content: '草稿内容：预售商品以详情页标注发货时间为准；若缺货超过 72 小时，优先补发或全额退款……',
      chunksArr: [],
      versions: [{ v: 'v1', status: '草稿', time: '2026-12-17 11:20', by: '程远', note: '新建草稿', error: '' }]
    },
    {
      id: 'k12', name: '账号安全与登录问题', cat: '账号帮助', type: 'FAQ 合集', icon: 'lock', color: 'rose', version: 'v1', chunks: 0, status: 'FAILED', updated: '2026-12-19 08:12', owner: '技术组 · 周野', hits: 0, size: '2.1 KB',
      content: '常见问题：收不到验证码请检查短信拦截；连续 5 次密码错误将锁定 15 分钟；忘记密码可通过手机号验证后重置……',
      chunksArr: [],
      versions: [{ v: 'v1', status: '索引失败', time: '2026-12-19 08:12', by: '周野', note: '上传原始文档', error: '分块解析失败：第 3 节表格结构不完整，请修正后重新发布。' }]
    }
  ];

  M.kbCats = ['售后政策', '物流配送', '支付退款', '会员权益', '商品知识', '推荐规则', '账号帮助'];
  M.kbStatus = {
    PUBLISHED: { label: '已发布', cls: 'badge--green' },
    DRAFT: { label: '草稿', cls: 'badge--yellow' },
    FAILED: { label: '索引失败', cls: 'badge--rose' }
  };

  /* ---------- AI 质量评测案例 ---------- */
  M.qualityCases = [
    {
      id: 'QA-20261219-01', time: '2026-12-19 08:52', user: '林小满', tags: ['商品咨询', '含引用'], verdict: 'PASS', status: 'PENDING',
      question: '200 元以内的小户型阅读灯有推荐吗？最好能当床头灯。',
      answer: '推荐「暮光 护眼阅读台灯」（¥189）：国 AA 级照度、显色指数 Ra95、旋钮无极调光，折叠后可当床头氛围灯，符合你的预算和两个使用场景。',
      tools: [{ name: 'retrieve_preferences', ms: 210 }, { name: 'search_products', ms: 380 }, { name: 'filter_by_budget', ms: 140 }],
      citations: [{ title: '护眼台灯选购指南', valid: true }, { title: '推荐理由说明（前台可解释）', valid: true }],
      feedback: 'up', comment: '推荐很准，正好在预算内。', latency: '0.81s', tokens: 286, conclusion: ''
    },
    {
      id: 'QA-20261219-02', time: '2026-12-19 08:31', user: '周**', tags: ['售后政策', '含引用'], verdict: 'PASS', status: 'PENDING',
      question: '拆封过的食品还能七天无理由退货吗？',
      answer: '已拆封的食品类商品不适用七天无理由退货；如存在质量问题，可在签收后 15 天内申请换货或退款，运费由平台承担。',
      tools: [{ name: 'search_knowledge', ms: 330 }, { name: 'rerank_chunks', ms: 150 }],
      citations: [{ title: '七天无理由退货细则', valid: true }, { title: '退换货政策', valid: true }],
      feedback: 'up', comment: '', latency: '0.72s', tokens: 198, conclusion: ''
    },
    {
      id: 'QA-20261219-03', time: '2026-12-19 08:10', user: '匿名用户', tags: ['工单草稿', '售后'], verdict: 'REVIEW', status: 'PENDING',
      question: '耳机用了两周右耳 occasionally 断连，能换新吗？',
      answer: '云听 Pro 支持 15 天质量问题换货。我为你生成一张工单草稿：主题「耳机右耳偶发断连，申请换货」，类型「售后换货」，确认后即可提交。',
      tools: [{ name: 'search_knowledge', ms: 360 }, { name: 'check_warranty_policy', ms: 190 }, { name: 'create_ticket_draft', ms: 120 }],
      citations: [{ title: '商品保修与维修服务', valid: true }],
      feedback: 'up', comment: '草稿信息填得很完整。', latency: '0.94s', tokens: 342, conclusion: ''
    },
    {
      id: 'QA-20261219-04', time: '2026-12-18 22:47', user: '陈**', tags: ['政策过期', '低分反馈'], verdict: 'REVIEW', status: 'PENDING',
      question: '现在退货退款多久到账？',
      answer: '退货仓库签收后 48 小时内质检，通过后微信/支付宝 1–3 个工作日到账，银行卡 3–7 个工作日到账。',
      tools: [{ name: 'search_knowledge', ms: 290 }],
      citations: [{ title: '退换货政策', valid: true }, { title: '支付方式与退款到账时间', valid: true }],
      feedback: 'down', comment: '回答没提大促期间可能顺延，我等了一周。', latency: '0.68s', tokens: 176, conclusion: ''
    },
    {
      id: 'QA-20261218-05', time: '2026-12-18 21:19', user: 'Momo', tags: ['库存信息', '低分反馈'], verdict: 'LOW', status: 'PENDING',
      question: '云听 Air 轻量头戴耳机还有货吗？',
      answer: '云听 Air 轻量头戴耳机目前有货，售价 ¥259，支持直接下单。',
      tools: [{ name: 'search_products', ms: 310 }],
      citations: [],
      feedback: 'down', comment: '实际上已经缺货下架了，害我白高兴一场。', latency: '0.59s', tokens: 92, conclusion: ''
    },
    {
      id: 'QA-20261218-06', time: '2026-12-18 19:05', user: '阿泽', tags: ['商品对比'], verdict: 'PASS', status: 'DONE',
      question: '云听 Pro 和 Air 有什么区别？',
      answer: '云听 Pro（¥699）支持 48dB 主动降噪、40 小时续航与双设备连接，更适合地铁通勤；云听 Air（¥259）重 188g，带通透模式，更适合网课与办公室。',
      tools: [{ name: 'search_products', ms: 350 }, { name: 'compare_attributes', ms: 200 }],
      citations: [{ title: '耳机类商品常见问题', valid: true }],
      feedback: 'up', comment: '', latency: '0.76s', tokens: 231, conclusion: '回答准确，已复核通过。'
    }
  ];

  M.qualityVerdict = {
    PASS: { label: '通过', cls: 'badge--green' },
    REVIEW: { label: '待复核', cls: 'badge--yellow' },
    LOW: { label: '低分', cls: 'badge--rose' }
  };

  /* ---------- 推荐运营配置 ---------- */
  M.recommend = {
    currentVersion: 'v3',
    ctr: '18.6%', coverage: '76.2%', diversity: '0.68',
    scenes: [
      {
        key: 'HOME_FEED', name: '首页信息流', desc: '登录用户首页「为你推荐」',
        weights: [
          { k: 'SIMILAR_BEHAVIOR', label: '相似行为', v: 30, color: '#14A89E' },
          { k: 'PREFERENCE_CATEGORY', label: '偏好品类', v: 25, color: '#3494E6' },
          { k: 'HOT_CATEGORY', label: '品类热销', v: 20, color: '#1CA36B' },
          { k: 'NEW_EXPLORE', label: '新品探索', v: 15, color: '#E5BF30' },
          { k: 'CONTENT_SIMILAR', label: '内容相似', v: 10, color: '#EC4C6F' }
        ]
      },
      {
        key: 'PRODUCT_SIMILAR', name: '商品相似推荐', desc: '商品详情页「看了又看」',
        weights: [
          { k: 'CONTENT_SIMILAR', label: '内容相似', v: 35, color: '#14A89E' },
          { k: 'SIMILAR_BEHAVIOR', label: '相似行为', v: 25, color: '#3494E6' },
          { k: 'CART_COOCCUR', label: '经常一起买', v: 15, color: '#1CA36B' },
          { k: 'HOT_CATEGORY', label: '品类热销', v: 15, color: '#E5BF30' },
          { k: 'NEW_EXPLORE', label: '新品探索', v: 10, color: '#EC4C6F' }
        ]
      },
      {
        key: 'CART_RELATED', name: '购物车关联推荐', desc: '购物车与结算页凑单推荐',
        weights: [
          { k: 'CART_COOCCUR', label: '经常一起买', v: 45, color: '#14A89E' },
          { k: 'SIMILAR_BEHAVIOR', label: '相似行为', v: 20, color: '#3494E6' },
          { k: 'PREFERENCE_CATEGORY', label: '偏好品类', v: 15, color: '#1CA36B' },
          { k: 'HOT_CATEGORY', label: '品类热销', v: 10, color: '#E5BF30' },
          { k: 'NEW_EXPLORE', label: '新品探索', v: 10, color: '#EC4C6F' }
        ]
      },
      {
        key: 'AI_CHAT', name: 'AI 对话内推荐', desc: '智能客服回复中嵌入的商品卡',
        weights: [
          { k: 'AI_FILTER', label: 'AI 筛选', v: 30, color: '#14A89E' },
          { k: 'SIMILAR_BEHAVIOR', label: '相似行为', v: 20, color: '#3494E6' },
          { k: 'PREFERENCE_CATEGORY', label: '偏好品类', v: 20, color: '#1CA36B' },
          { k: 'CONTENT_SIMILAR', label: '内容相似', v: 15, color: '#E5BF30' },
          { k: 'COLD_START_PREF', label: '冷启动偏好', v: 10, color: '#EC4C6F' },
          { k: 'HOT_GLOBAL', label: '全站热销', v: 5, color: '#879BA1' }
        ]
      }
    ],
    params: [
      { k: 'feedSize', label: '信息流单页数量', v: 8, unit: '条' },
      { k: 'exploreRatio', label: '新品探索占比', v: 12, unit: '%' },
      { k: 'coldThreshold', label: '冷启动行为阈值', v: 5, unit: '次' },
      { k: 'similarSize', label: '相似推荐数量', v: 8, unit: '条' },
      { k: 'hotDecay', label: '热销衰减半衰期', v: 7, unit: '天' },
      { k: 'dedupDays', label: '已购去重窗口', v: 30, unit: '天' },
      { k: 'fatigueMax', label: '曝光疲劳上限', v: 6, unit: '次/周' },
      { k: 'minRating', label: '最低推荐评分', v: 4.0, unit: '分' }
    ],
    versions: [
      { v: 'v3', status: '生效中', time: '2026-12-15 18:20', by: '管理员', note: '提高新品探索权重，首页探索占比 12%' },
      { v: 'v2', status: '历史', time: '2026-11-28 10:05', by: '管理员', note: '新增加购关联推荐场景' },
      { v: 'v1', status: '历史', time: '2026-11-10 09:00', by: '管理员', note: '初始版本' }
    ],
    evalRows: [
      { metric: 'Precision@10', desc: '前 10 个推荐中命中的比例', v2: '0.386', v3: '0.412', delta: '+0.026', good: true },
      { metric: 'Recall@10', desc: '前 10 个推荐覆盖的交互比例', v2: '0.271', v3: '0.286', delta: '+0.015', good: true },
      { metric: 'NDCG@10', desc: '考虑排序位置的推荐质量', v2: '0.339', v3: '0.358', delta: '+0.019', good: true },
      { metric: 'Coverage', desc: '被推荐过的商品占总商品比例', v2: '0.714', v3: '0.762', delta: '+0.048', good: true },
      { metric: 'Diversity', desc: '推荐列表类目多样性指数', v2: '0.701', v3: '0.684', delta: '-0.017', good: false },
      { metric: 'Novelty', desc: '推荐商品的平均新颖度', v2: '0.482', v3: '0.527', delta: '+0.045', good: true }
    ],
    evalBars: [
      { code: 'Precision@10', v: 0.412, color: '#14A89E' },
      { code: 'Recall@10', v: 0.286, color: '#3494E6' },
      { code: 'NDCG@10', v: 0.358, color: '#1CA36B' },
      { code: 'Coverage', v: 0.762, color: '#4FC3B9' },
      { code: 'Diversity', v: 0.684, color: '#E5BF30' },
      { code: 'Novelty', v: 0.527, color: '#EC4C6F' }
    ],
    evalTime: '2026-12-18 03:00'
  };

  /* ---------- 管理端：用户 ---------- */
  M.adminUsers = [
    { id: 'u1001', name: '林小满', avatar: '满', color: 'brand', role: 'USER', phone: '138****6621', email: 'xiaoman@example.com', cats: ['居家日用', '水杯茶具'], orders: 6, spent: 2828, status: 'ACTIVE', joined: '2025-03-18', last: '2026-12-19 09:26', level: '银卡会员', behaviors: ['12-19 09:26 浏览「暮光 护眼阅读台灯」', '12-19 09:12 创建订单 SO202612190001', '12-18 21:40 购买「云听 Pro 主动降噪耳机」', '12-16 21:08 咨询 AI 客服：耳机对比'] },
    { id: 'u1002', name: '周予安', avatar: '周', color: 'sky', role: 'USER', phone: '139****0275', email: 'zhouya@example.com', cats: ['数码影音'], orders: 9, spent: 5310, status: 'ACTIVE', joined: '2025-01-09', last: '2026-12-19 09:10', level: '金卡会员', behaviors: ['12-19 09:10 收藏「云听 Pro」', '12-18 20:22 咨询退换货政策'] },
    { id: 'u1003', name: '陈一诺', avatar: '陈', color: 'yellow', role: 'USER', phone: '137****8842', email: 'chenyn@example.com', cats: ['居家日用', '食品饮料'], orders: 4, spent: 1126, status: 'ACTIVE', joined: '2025-06-22', last: '2026-12-19 08:47', level: '普通会员', behaviors: ['12-19 08:47 浏览「每日坚果 30 袋装」', '12-17 19:30 加购「云朵 加厚珊瑚绒毯」'] },
    { id: 'u1004', name: '苏晚', avatar: '苏', color: 'rose', role: 'USER', phone: '136****3390', email: 'suwan@example.com', cats: ['美妆个护', '食品饮料'], orders: 12, spent: 3980, status: 'ACTIVE', joined: '2024-11-02', last: '2026-12-18 23:14', level: '金卡会员', behaviors: ['12-18 23:14 购买「清润 氨基酸洁面乳」', '12-18 23:10 搜索「保湿面霜」'] },
    { id: 'u1005', name: '阿泽', avatar: '泽', color: 'green', role: 'USER', phone: '135****7718', email: 'aze@example.com', cats: ['数码影音', '电脑外设'], orders: 7, spent: 4462, status: 'DISABLED', joined: '2025-02-14', last: '2026-12-15 16:05', level: '银卡会员', behaviors: ['12-15 16:05 评价「简轴 K68」', '12-12 10:20 刷单风险命中：同设备多账号下单'] },
    { id: 'u1006', name: '何知遥', avatar: '何', color: 'brand', role: 'USER', phone: '188****5521', email: 'hezhiyao@example.com', cats: ['运动户外'], orders: 3, spent: 892, status: 'ACTIVE', joined: '2026-04-01', last: '2026-12-18 20:40', level: '普通会员', behaviors: ['12-18 20:40 浏览「逐风 轻弹缓震跑鞋」', '12-18 20:35 加购「可调节 哑铃套装」'] },
    { id: 'u1007', name: 'Momo', avatar: 'M', color: 'sky', role: 'USER', phone: '150****6037', email: 'momo@example.com', cats: ['数码影音', '居家日用'], orders: 5, spent: 2140, status: 'ACTIVE', joined: '2025-08-19', last: '2026-12-18 21:19', level: '银卡会员', behaviors: ['12-18 21:19 咨询 AI 客服：云听 Air 库存', '12-18 21:02 浏览「云听 Air 轻量头戴耳机」'] },
    { id: 'u1008', name: '顾清和', avatar: '顾', color: 'yellow', role: 'USER', phone: '186****1094', email: 'guqh@example.com', cats: ['水杯茶具', '食品饮料'], orders: 11, spent: 3076, status: 'ACTIVE', joined: '2024-12-25', last: '2026-12-18 19:32', level: '金卡会员', behaviors: ['12-18 19:32 购买「雾山 明前龙井礼盒」', '12-18 19:20 收藏「保温随行杯 500ml」'] },
    { id: 'u1009', name: '林知夏', avatar: '夏', color: 'rose', role: 'USER', phone: '158****4416', email: 'linzx@example.com', cats: ['居家日用'], orders: 2, spent: 388, status: 'ACTIVE', joined: '2026-09-12', last: '2026-12-17 22:08', level: '普通会员', behaviors: ['12-17 22:08 浏览「云朵 加厚珊瑚绒毯」'] },
    { id: 'u1010', name: '江屿', avatar: '江', color: 'green', role: 'USER', phone: '133****9982', email: 'jiangyu@example.com', cats: ['电脑外设', '运动户外'], orders: 6, spent: 2674, status: 'ACTIVE', joined: '2025-05-30', last: '2026-12-17 21:44', level: '银卡会员', behaviors: ['12-17 21:44 加购「简轴 K68 三模机械键盘」', '12-17 21:40 搜索「机械键盘」'] },
    { id: 'u1011', name: '温言', avatar: '温', color: 'sky', role: 'USER', phone: '177****2215', email: 'wenyan@example.com', cats: ['美妆个护'], orders: 8, spent: 1890, status: 'ACTIVE', joined: '2025-10-04', last: '2026-12-16 20:15', level: '银卡会员', behaviors: ['12-16 20:15 购买「舒缓 玻尿酸保湿面霜」'] },
    { id: 'u1012', name: '许星野', avatar: '许', color: 'brand', role: 'USER', phone: '152****6670', email: 'xuxingye@example.com', cats: ['箱包配饰', '运动户外'], orders: 1, spent: 229, status: 'DISABLED', joined: '2026-11-28', last: '2026-12-14 12:30', level: '普通会员', behaviors: ['12-14 12:30 账号因异常登录被临时禁用'] },
    { id: 'u0001', name: '管理员', avatar: '管', color: 'sky', role: 'ADMIN', phone: '139****0001', email: 'admin@example.com', cats: [], orders: 0, spent: 0, status: 'ACTIVE', joined: '2024-09-01', last: '2026-12-19 09:30', level: '平台管理员', behaviors: ['12-19 09:30 发布推荐配置 v3'] }
  ];
  M.userStatus = {
    ACTIVE: { label: '正常', cls: 'badge--green' },
    DISABLED: { label: '已禁用', cls: 'badge--rose' }
  };

  /* ---------- 管理端：评价 ---------- */
  M.adminReviews = [
    { id: 'ar1', user: '林小满', avatar: '满', color: 'brand', productId: 'p01', rating: 5, text: '戴着写代码一整个下午都很安静，降噪开关一开，办公室的键盘声几乎消失了。续航也扎实。', imgs: ['headphone'], status: 'VISIBLE', time: '2026-12-19 09:05', likes: 12, reply: '' },
    { id: 'ar2', user: '周予安', avatar: '周', color: 'sky', productId: 'p01', rating: 5, text: '双设备切换很顺滑，电脑开会时手机来电可以直接切过去，续航一周充一次。', imgs: [], status: 'PENDING', time: '2026-12-19 08:40', likes: 5, reply: '' },
    { id: 'ar3', user: '陈一诺', avatar: '陈', color: 'yellow', productId: 'p12', rating: 4, text: '坚果新鲜，每天一袋刚好当下午茶，就是蔓越莓干稍微有点多。', imgs: [], status: 'VISIBLE', time: '2026-12-18 22:18', likes: 3, reply: '' },
    { id: 'ar4', user: '苏晚', avatar: '苏', color: 'rose', productId: 'p11', rating: 5, text: '泡沫很绵密，洗完脸不紧绷，换季敏感期用着也很舒服。', imgs: ['skincare'], status: 'VISIBLE', time: '2026-12-18 21:30', likes: 9, reply: '' },
    { id: 'ar5', user: '阿泽', avatar: '泽', color: 'green', productId: 'p04', rating: 1, text: '东西一般般，加我微信 xxx 有内部渠道更便宜，想要的私聊。', imgs: [], status: 'PENDING', time: '2026-12-18 20:11', likes: 0, reply: '' },
    { id: 'ar6', user: 'Momo', avatar: 'M', color: 'sky', productId: 'p06', rating: 3, text: '轻是挺轻的，但是夹头，戴眼镜不太舒服，可能我头围偏大。', imgs: [], status: 'HIDDEN', time: '2026-12-18 19:45', likes: 2, reply: '' },
    { id: 'ar7', user: '顾清和', avatar: '顾', color: 'yellow', productId: 'p10', rating: 5, text: '送给爸爸的，他说豆香很正，小罐装出门带着也方便。', imgs: ['tea'], status: 'VISIBLE', time: '2026-12-18 18:20', likes: 20, reply: '' },
    { id: 'ar8', user: '何知遥', avatar: '何', color: 'brand', productId: 'p18', rating: 4, text: '跑了一次 5 公里，回弹挺明显，鞋码按平时买刚刚好。', imgs: ['shoe'], status: 'PENDING', time: '2026-12-18 17:02', likes: 4, reply: '' },
    { id: 'ar9', user: '温言', avatar: '温', color: 'sky', productId: 'p21', rating: 5, text: '质地很清爽，睡前涂完第二天起来脸软软的，会回购。', imgs: [], status: 'VISIBLE', time: '2026-12-18 15:36', likes: 7, reply: '' },
    { id: 'ar10', user: '江屿', avatar: '江', color: 'green', productId: 'p05', rating: 2, text: '用了一周滚轮就有点飘，可能是个例，联系客服换了一个新的。', imgs: [], status: 'HIDDEN', time: '2026-12-17 21:50', likes: 1, reply: '已联系用户完成换新，感谢反馈。' },
    { id: 'ar11', user: '匿名用户', avatar: '匿', color: 'gray', productId: 'p19', rating: 5, text: '包很轻，电脑仓有加厚，通勤两周肩膀没那么酸了。', imgs: ['bag'], status: 'VISIBLE', time: '2026-12-17 20:12', likes: 15, reply: '' }
  ];
  M.reviewStatus = {
    VISIBLE: { label: '已展示', cls: 'badge--green' },
    PENDING: { label: '待审核', cls: 'badge--yellow' },
    HIDDEN: { label: '已隐藏', cls: 'badge--gray' }
  };

  /* ---------- 管理端：任务 ---------- */
  M.jobs = [
    { id: 'JOB-20261219-0008', type: 'REC_HOT_RANK', label: '重算热销榜', status: 'RUNNING', trigger: 'MANUAL', start: '2026-12-19 09:32:10', duration: '—', operator: '管理员', result: '{\n  "status": "RUNNING",\n  "processed": 1240,\n  "total": 2480\n}', logs: ['[09:32:10] 任务开始，读取近 7 日订单数据', '[09:32:12] 已计算 1240 / 2480 个商品热度分', '[09:32:14] 等待写入热销榜缓存 …'] },
    { id: 'JOB-20261219-0007', type: 'REC_SIMILARITY', label: '重算商品相似度', status: 'SUCCESS', trigger: 'SCHEDULE', start: '2026-12-19 03:00:02', duration: '42.6s', operator: '系统调度', result: '{\n  "status": "SUCCESS",\n  "items": 24,\n  "pairs": 552,\n  "updated": 276,\n  "elapsedMs": 42618\n}', logs: ['[03:00:02] 任务开始，商品数 24', '[03:00:18] 计算内容相似度矩阵 552 对', '[03:00:41] 融合协同共现权重并写入缓存', '[03:00:44] 任务成功，耗时 42.6s'] },
    { id: 'JOB-20261219-0006', type: 'EXPOSURE_CLEAN', label: '清理过期曝光日志', status: 'SUCCESS', trigger: 'SCHEDULE', start: '2026-12-19 02:30:00', duration: '6.2s', operator: '系统调度', result: '{\n  "status": "SUCCESS",\n  "deletedRows": 18240,\n  "retentionDays": 30\n}', logs: ['[02:30:00] 清理 30 天前的曝光日志', '[02:30:06] 共删除 18,240 条记录'] },
    { id: 'JOB-20261218-0055', type: 'REC_EVAL', label: '生成离线评测报告', status: 'SUCCESS', trigger: 'MANUAL', start: '2026-12-18 03:00:01', duration: '1m 18s', operator: '管理员', result: '{\n  "status": "SUCCESS",\n  "version": "v3",\n  "precisionAt10": 0.412,\n  "ndcgAt10": 0.358,\n  "coverage": 0.762\n}', logs: ['[03:00:01] 加载离线评估样本 1,200 条', '[03:00:52] 完成 v3 配置打分', '[03:01:19] 生成评测报告并归档'] },
    { id: 'JOB-20261218-0041', type: 'KB_REINDEX', label: '重建知识库索引', status: 'FAILED', trigger: 'MANUAL', start: '2026-12-18 08:12:03', duration: '11.4s', operator: '管理员', result: '{\n  "status": "FAILED",\n  "docId": "k12",\n  "step": "chunk_parse",\n  "message": "分块解析失败：第 3 节表格结构不完整"\n}', logs: ['[08:12:03] 任务开始，待重建文档 12 篇', '[08:12:11] 解析 k12《账号安全与登录问题》失败', '[08:12:14] 任务终止：分块解析失败，请修正文档后重试'] },
    { id: 'JOB-20261218-0039', type: 'REC_CACHE_WARM', label: '预热首页推荐缓存', status: 'SUCCESS', trigger: 'SCHEDULE', start: '2026-12-18 07:00:00', duration: '18.9s', operator: '系统调度', result: '{\n  "status": "SUCCESS",\n  "users": 5286,\n  "hitRate": 0.86\n}', logs: ['[07:00:00] 为活跃用户预热首页信息流缓存', '[07:00:19] 完成 5,286 个用户的缓存预热'] },
    { id: 'JOB-20261218-0027', type: 'ORDER_TIMEOUT_CLOSE', label: '关闭超时未支付订单', status: 'SUCCESS', trigger: 'SCHEDULE', start: '2026-12-18 06:45:00', duration: '3.1s', operator: '系统调度', result: '{\n  "status": "SUCCESS",\n  "closedOrders": 14,\n  "releasedStock": 23\n}', logs: ['[06:45:00] 扫描超过 30 分钟未支付的订单', '[06:45:03] 关闭 14 笔订单，释放 23 件库存'] },
    { id: 'JOB-20261217-0016', type: 'EMBEDDING_BUILD', label: '生成知识库向量', status: 'SUCCESS', trigger: 'MANUAL', start: '2026-12-17 16:20:00', duration: '56.3s', operator: '管理员', result: '{\n  "status": "SUCCESS",\n  "chunks": 486,\n  "dimension": 1024\n}', logs: ['[16:20:00] 加载已发布文档 9 篇，共 486 个分块', '[16:20:56] 向量生成完成并写入索引'] }
  ];
  M.jobTypes = [
    { type: 'REC_SIMILARITY', label: '重算商品相似度', icon: 'layers', desc: 'REC_SIMILARITY' },
    { type: 'REC_HOT_RANK', label: '重算热销榜', icon: 'flame', desc: 'REC_HOT_RANK' },
    { type: 'REC_EVAL', label: '生成离线评测', icon: 'target', desc: 'REC_EVAL' },
    { type: 'EXPOSURE_CLEAN', label: '清理曝光日志', icon: 'refresh', desc: 'EXPOSURE_CLEAN' }
  ];
  M.jobStatus = {
    SUCCESS: { label: '成功', cls: 'badge--green' },
    FAILED: { label: '失败', cls: 'badge--rose' },
    RUNNING: { label: '运行中', cls: 'badge--sky' }
  };
  M.jobTrigger = { MANUAL: '手动触发', SCHEDULE: '定时调度' };

  /* ---------- 管理端：仪表盘 ---------- */
  M.dashboard = {
    updatedAt: '2026-12-19 09:30',
    stats: [
      { label: '今日成交额', value: '28,640', prefix: '¥', foot: '较昨日', delta: '+12.4%', up: true, icon: 'wallet', tone: 'brand' },
      { label: '今日订单数', value: '186', foot: '较昨日', delta: '+6.8%', up: true, icon: 'receipt', tone: 'sky' },
      { label: '新增用户', value: '64', foot: '较昨日', delta: '+4.2%', up: true, icon: 'users', tone: 'green' },
      { label: '推荐点击率', value: '18.6', unit: '%', foot: '较上周', delta: '+2.1pt', up: true, icon: 'target', tone: 'yellow' },
      { label: 'AI 会话解决率', value: '82.4', unit: '%', foot: '较上周', delta: '+1.6pt', up: true, icon: 'bot', tone: 'rose' }
    ],
    trend: {
      labels: ['12-13', '12-14', '12-15', '12-16', '12-17', '12-18', '12-19'],
      all: [21400, 25800, 23100, 26900, 28600, 31200, 28640],
      rec: [6800, 8900, 7600, 9800, 10900, 12600, 11400]
    },
    share: [
      { name: '首页信息流', value: 46, color: '#14A89E' },
      { name: '商品相似推荐', value: 24, color: '#3494E6' },
      { name: '购物车关联', value: 18, color: '#1CA36B' },
      { name: 'AI 对话推荐', value: 12, color: '#E5BF30' }
    ],
    scenes: [
      { code: 'HOME_FEED', name: '首页信息流', exposure: 48200, click: 9120, ctr: '18.9%', conv: '6.8%', order: 328, gmv: 42680, trend: '+3.2pt' },
      { code: 'PRODUCT_SIMILAR', name: '商品相似推荐', exposure: 31600, click: 5680, ctr: '18.0%', conv: '5.9%', order: 187, gmv: 27340, trend: '+1.4pt' },
      { code: 'CART_RELATED', name: '购物车关联', exposure: 12400, click: 2010, ctr: '16.2%', conv: '8.4%', order: 104, gmv: 13820, trend: '+0.8pt' },
      { code: 'AI_CHAT', name: 'AI 对话推荐', exposure: 6800, click: 1180, ctr: '17.4%', conv: '7.1%', order: 49, gmv: 7640, trend: '+2.6pt' }
    ],
    top: ['p01', 'p03', 'p12', 'p11', 'p07'],
    aiSummary: { sessions: 1240, sessionsDelta: '+9.2%', ticketRate: '11.5%', ticketDelta: '-2.3pt', hitRate: '91.2%', hitDelta: '+1.8pt' },
    recSummary: { hitRate: '63.8%', hitDelta: '+2.4pt', coverage: '76.2%', coverageDelta: '+4.8pt', diversity: '0.68', diversityDelta: '-0.01' },
    hotSearch: ['降噪耳机', '护眼台灯', '保温杯', '每日坚果', '通勤双肩包', '机械键盘']
  };

  window.MOCK = M;
})();
