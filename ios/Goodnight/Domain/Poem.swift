import Foundation

struct Poem: Identifiable, Equatable, Hashable {
    let id: Int
    let title: String
    let dynasty: String
    let author: String
    let lines: [String]

    var authorLine: String { "\(dynasty)·\(author)" }
    var charCount: Int { lines.reduce(0) { $0 + $1.count } }
}

enum PoemLibrary {
    static let all: [Poem] = [
        // 五言绝句
        Poem(id: 1, title: "静夜思", dynasty: "唐", author: "李白", lines: ["床前明月光", "疑是地上霜", "举头望明月", "低头思故乡"]),
        Poem(id: 2, title: "春晓", dynasty: "唐", author: "孟浩然", lines: ["春眠不觉晓", "处处闻啼鸟", "夜来风雨声", "花落知多少"]),
        Poem(id: 3, title: "宿建德江", dynasty: "唐", author: "孟浩然", lines: ["移舟泊烟渚", "日暮客愁新", "野旷天低树", "江清月近人"]),
        Poem(id: 4, title: "竹里馆", dynasty: "唐", author: "王维", lines: ["独坐幽篁里", "弹琴复长啸", "深林人不知", "明月来相照"]),
        Poem(id: 5, title: "鹿柴", dynasty: "唐", author: "王维", lines: ["空山不见人", "但闻人语响", "返景入深林", "复照青苔上"]),
        Poem(id: 6, title: "鸟鸣涧", dynasty: "唐", author: "王维", lines: ["人闲桂花落", "夜静春山空", "月出惊山鸟", "时鸣春涧中"]),
        Poem(id: 7, title: "相思", dynasty: "唐", author: "王维", lines: ["红豆生南国", "春来发几枝", "愿君多采撷", "此物最相思"]),
        Poem(id: 8, title: "杂诗三首·其二", dynasty: "唐", author: "王维", lines: ["君自故乡来", "应知故乡事", "来日绮窗前", "寒梅著花未"]),
        Poem(id: 9, title: "山中送别", dynasty: "唐", author: "王维", lines: ["山中相送罢", "日暮掩柴扉", "春草明年绿", "王孙归不归"]),
        Poem(id: 10, title: "白石滩", dynasty: "唐", author: "王维", lines: ["清浅白石滩", "绿蒲向堪把", "家住水东西", "浣纱明月下"]),
        Poem(id: 11, title: "辛夷坞", dynasty: "唐", author: "王维", lines: ["木末芙蓉花", "山中发红萼", "涧户寂无人", "纷纷开且落"]),
        Poem(id: 12, title: "栾家濑", dynasty: "唐", author: "王维", lines: ["飒飒秋雨中", "浅浅石溜泻", "跳波自相溅", "白鹭惊复下"]),
        Poem(id: 13, title: "登鹳雀楼", dynasty: "唐", author: "王之涣", lines: ["白日依山尽", "黄河入海流", "欲穷千里目", "更上一层楼"]),
        Poem(id: 14, title: "江雪", dynasty: "唐", author: "柳宗元", lines: ["千山鸟飞绝", "万径人踪灭", "孤舟蓑笠翁", "独钓寒江雪"]),
        Poem(id: 15, title: "寻隐者不遇", dynasty: "唐", author: "贾岛", lines: ["松下问童子", "言师采药去", "只在此山中", "云深不知处"]),
        Poem(id: 16, title: "独坐敬亭山", dynasty: "唐", author: "李白", lines: ["众鸟高飞尽", "孤云独去闲", "相看两不厌", "只有敬亭山"]),
        Poem(id: 17, title: "夜宿山寺", dynasty: "唐", author: "李白", lines: ["危楼高百尺", "手可摘星辰", "不敢高声语", "恐惊天上人"]),
        Poem(id: 18, title: "问刘十九", dynasty: "唐", author: "白居易", lines: ["绿蚁新醅酒", "红泥小火炉", "晚来天欲雪", "能饮一杯无"]),
        Poem(id: 19, title: "夜雪", dynasty: "唐", author: "白居易", lines: ["已讶衾枕冷", "复见窗户明", "夜深知雪重", "时闻折竹声"]),
        Poem(id: 20, title: "逢雪宿芙蓉山主人", dynasty: "唐", author: "刘长卿", lines: ["日暮苍山远", "天寒白屋贫", "柴门闻犬吠", "风雪夜归人"]),
        Poem(id: 21, title: "送灵澈上人", dynasty: "唐", author: "刘长卿", lines: ["苍苍竹林寺", "杳杳钟声晚", "荷笠带斜阳", "青山独归远"]),
        Poem(id: 22, title: "听弹琴", dynasty: "唐", author: "刘长卿", lines: ["泠泠七弦上", "静听松风寒", "古调虽自爱", "今人多不弹"]),
        Poem(id: 23, title: "秋夜寄邱员外", dynasty: "唐", author: "韦应物", lines: ["怀君属秋夜", "散步咏凉天", "山空松子落", "幽人应未眠"]),
        Poem(id: 24, title: "登乐游原", dynasty: "唐", author: "李商隐", lines: ["向晚意不适", "驱车登古原", "夕阳无限好", "只是近黄昏"]),
        Poem(id: 25, title: "山中", dynasty: "唐", author: "王勃", lines: ["长江悲已滞", "万里念将归", "况属高风晚", "山山黄叶飞"]),
        Poem(id: 26, title: "终南望余雪", dynasty: "唐", author: "祖咏", lines: ["终南阴岭秀", "积雪浮云端", "林表明霁色", "城中增暮寒"]),
        Poem(id: 27, title: "梅花", dynasty: "宋", author: "王安石", lines: ["墙角数枝梅", "凌寒独自开", "遥知不是雪", "为有暗香来"]),
        Poem(id: 28, title: "舟夜书所见", dynasty: "清", author: "查慎行", lines: ["月黑见渔灯", "孤光一点萤", "微微风簇浪", "散作满河星"]),
        Poem(id: 29, title: "十二月十五夜", dynasty: "清", author: "袁枚", lines: ["沉沉更鼓急", "渐渐人声绝", "吹灯窗更明", "月照一天雪"]),
        // 七言绝句
        Poem(id: 30, title: "枫桥夜泊", dynasty: "唐", author: "张继", lines: ["月落乌啼霜满天", "江枫渔火对愁眠", "姑苏城外寒山寺", "夜半钟声到客船"]),
        Poem(id: 31, title: "山行", dynasty: "唐", author: "杜牧", lines: ["远上寒山石径斜", "白云生处有人家", "停车坐爱枫林晚", "霜叶红于二月花"]),
        Poem(id: 32, title: "秋夕", dynasty: "唐", author: "杜牧", lines: ["银烛秋光冷画屏", "轻罗小扇扑流萤", "天阶夜色凉如水", "卧看牵牛织女星"]),
        Poem(id: 33, title: "泊秦淮", dynasty: "唐", author: "杜牧", lines: ["烟笼寒水月笼沙", "夜泊秦淮近酒家", "商女不知亡国恨", "隔江犹唱后庭花"]),
        Poem(id: 34, title: "峨眉山月歌", dynasty: "唐", author: "李白", lines: ["峨眉山月半轮秋", "影入平羌江水流", "夜发清溪向三峡", "思君不见下渝州"]),
        Poem(id: 35, title: "闻王昌龄左迁龙标遥有此寄", dynasty: "唐", author: "李白", lines: ["杨花落尽子规啼", "闻道龙标过五溪", "我寄愁心与明月", "随君直到夜郎西"]),
        Poem(id: 36, title: "春夜洛城闻笛", dynasty: "唐", author: "李白", lines: ["谁家玉笛暗飞声", "散入春风满洛城", "此夜曲中闻折柳", "何人不起故园情"]),
        Poem(id: 37, title: "望洞庭", dynasty: "唐", author: "刘禹锡", lines: ["湖光秋月两相和", "潭面无风镜未磨", "遥望洞庭山水翠", "白银盘里一青螺"]),
        Poem(id: 38, title: "乌衣巷", dynasty: "唐", author: "刘禹锡", lines: ["朱雀桥边野草花", "乌衣巷口夕阳斜", "旧时王谢堂前燕", "飞入寻常百姓家"]),
        Poem(id: 39, title: "秋词·其一", dynasty: "唐", author: "刘禹锡", lines: ["自古逢秋悲寂寥", "我言秋日胜春朝", "晴空一鹤排云上", "便引诗情到碧霄"]),
        Poem(id: 40, title: "浪淘沙·其一", dynasty: "唐", author: "刘禹锡", lines: ["九曲黄河万里沙", "浪淘风簸自天涯", "如今直上银河去", "同到牵牛织女家"]),
        Poem(id: 41, title: "十五夜望月", dynasty: "唐", author: "王建", lines: ["中庭地白树栖鸦", "冷露无声湿桂花", "今夜月明人尽望", "不知秋思落谁家"]),
        Poem(id: 42, title: "月夜", dynasty: "唐", author: "刘方平", lines: ["更深月色半人家", "北斗阑干南斗斜", "今夜偏知春气暖", "虫声新透绿窗纱"]),
        Poem(id: 43, title: "霜月", dynasty: "唐", author: "李商隐", lines: ["初闻征雁已无蝉", "百尺楼高水接天", "青女素娥俱耐冷", "月中霜里斗婵娟"]),
        Poem(id: 44, title: "嫦娥", dynasty: "唐", author: "李商隐", lines: ["云母屏风烛影深", "长河渐落晓星沉", "嫦娥应悔偷灵药", "碧海青天夜夜心"]),
        Poem(id: 45, title: "夜雨寄北", dynasty: "唐", author: "李商隐", lines: ["君问归期未有期", "巴山夜雨涨秋池", "何当共剪西窗烛", "却话巴山夜雨时"]),
        Poem(id: 46, title: "滁州西涧", dynasty: "唐", author: "韦应物", lines: ["独怜幽草涧边生", "上有黄鹂深树鸣", "春潮带雨晚来急", "野渡无人舟自横"]),
        Poem(id: 47, title: "江楼感旧", dynasty: "唐", author: "赵嘏", lines: ["独上江楼思渺然", "月光如水水如天", "同来望月人何处", "风景依稀似去年"]),
        Poem(id: 48, title: "夜上受降城闻笛", dynasty: "唐", author: "李益", lines: ["回乐烽前沙似雪", "受降城外月如霜", "不知何处吹芦管", "一夜征人尽望乡"]),
        Poem(id: 49, title: "题龙阳县青草湖", dynasty: "唐", author: "唐温如", lines: ["西风吹老洞庭波", "一夜湘君白发多", "醉后不知天在水", "满船清梦压星河"]),
        Poem(id: 50, title: "村夜", dynasty: "唐", author: "白居易", lines: ["霜草苍苍虫切切", "村南村北行人绝", "独出门前望野田", "月明荞麦花如雪"]),
        Poem(id: 51, title: "暮江吟", dynasty: "唐", author: "白居易", lines: ["一道残阳铺水中", "半江瑟瑟半江红", "可怜九月初三夜", "露似真珠月似弓"]),
        Poem(id: 52, title: "邯郸冬至夜思家", dynasty: "唐", author: "白居易", lines: ["邯郸驿里逢冬至", "抱膝灯前影伴身", "想得家中夜深坐", "还应说着远行人"]),
        Poem(id: 53, title: "约客", dynasty: "宋", author: "赵师秀", lines: ["黄梅时节家家雨", "青草池塘处处蛙", "有约不来过夜半", "闲敲棋子落灯花"]),
        Poem(id: 54, title: "寒夜", dynasty: "宋", author: "杜耒", lines: ["寒夜客来茶当酒", "竹炉汤沸火初红", "寻常一样窗前月", "才有梅花便不同"]),
        Poem(id: 55, title: "夏夜追凉", dynasty: "宋", author: "杨万里", lines: ["夜热依然午热同", "开门小立月明中", "竹深树密虫鸣处", "时有微凉不是风"]),
        Poem(id: 56, title: "泊船瓜洲", dynasty: "宋", author: "王安石", lines: ["京口瓜洲一水间", "钟山只隔数重山", "春风又绿江南岸", "明月何时照我还"]),
        // 五言律诗
        Poem(id: 57, title: "望月怀远", dynasty: "唐", author: "张九龄", lines: ["海上生明月", "天涯共此时", "情人怨遥夜", "竟夕起相思", "灭烛怜光满", "披衣觉露滋", "不堪盈手赠", "还寝梦佳期"]),
        Poem(id: 58, title: "山居秋暝", dynasty: "唐", author: "王维", lines: ["空山新雨后", "天气晚来秋", "明月松间照", "清泉石上流", "竹喧归浣女", "莲动下渔舟", "随意春芳歇", "王孙自可留"]),
        Poem(id: 59, title: "春夜喜雨", dynasty: "唐", author: "杜甫", lines: ["好雨知时节", "当春乃发生", "随风潜入夜", "润物细无声", "野径云俱黑", "江船火独明", "晓看红湿处", "花重锦官城"]),
        Poem(id: 60, title: "月夜忆舍弟", dynasty: "唐", author: "杜甫", lines: ["戍鼓断人行", "边秋一雁声", "露从今夜白", "月是故乡明", "有弟皆分散", "无家问死生", "寄书长不达", "况乃未休兵"]),
        // 词曲
        Poem(id: 61, title: "如梦令·昨夜雨疏风骤", dynasty: "宋", author: "李清照", lines: ["昨夜雨疏风骤", "浓睡不消残酒", "试问卷帘人", "却道海棠依旧", "知否", "知否", "应是绿肥红瘦"]),
        Poem(id: 62, title: "如梦令·常记溪亭日暮", dynasty: "宋", author: "李清照", lines: ["常记溪亭日暮", "沉醉不知归路", "兴尽晚回舟", "误入藕花深处", "争渡", "争渡", "惊起一滩鸥鹭"]),
        Poem(id: 63, title: "相见欢·无言独上西楼", dynasty: "五代", author: "李煜", lines: ["无言独上西楼", "月如钩", "寂寞梧桐深院锁清秋", "剪不断", "理还乱", "是离愁", "别是一般滋味在心头"]),
        Poem(id: 64, title: "虞美人·春花秋月何时了", dynasty: "五代", author: "李煜", lines: ["春花秋月何时了", "往事知多少", "小楼昨夜又东风", "故国不堪回首月明中", "雕栏玉砌应犹在", "只是朱颜改", "问君能有几多愁", "恰似一江春水向东流"]),
        Poem(id: 65, title: "西江月·夜行黄沙道中", dynasty: "宋", author: "辛弃疾", lines: ["明月别枝惊鹊", "清风半夜鸣蝉", "稻花香里说丰年", "听取蛙声一片", "七八个星天外", "两三点雨山前", "旧时茅店社林边", "路转溪桥忽见"]),
        Poem(id: 66, title: "浣溪沙·一曲新词酒一杯", dynasty: "宋", author: "晏殊", lines: ["一曲新词酒一杯", "去年天气旧亭台", "夕阳西下几时回", "无可奈何花落去", "似曾相识燕归来", "小园香径独徘徊"]),
        Poem(id: 67, title: "生查子·元夕", dynasty: "宋", author: "欧阳修", lines: ["去年元夜时", "花市灯如昼", "月上柳梢头", "人约黄昏后", "今年元夜时", "月与灯依旧", "不见去年人", "泪湿春衫袖"]),
        Poem(id: 68, title: "长相思·山一程", dynasty: "清", author: "纳兰性德", lines: ["山一程", "水一程", "身向榆关那畔行", "夜深千帐灯", "风一更", "雪一更", "聒碎乡心梦不成", "故园无此声"]),
        Poem(id: 69, title: "天净沙·秋思", dynasty: "元", author: "马致远", lines: ["枯藤老树昏鸦", "小桥流水人家", "古道西风瘦马", "夕阳西下", "断肠人在天涯"]),
        Poem(id: 70, title: "渔歌子", dynasty: "唐", author: "张志和", lines: ["西塞山前白鹭飞", "桃花流水鳜鱼肥", "青箬笠", "绿蓑衣", "斜风细雨不须归"]),
        // 传统节日
        Poem(id: 71, title: "元日", dynasty: "宋", author: "王安石", lines: ["爆竹声中一岁除", "春风送暖入屠苏", "千门万户曈曈日", "总把新桃换旧符"]),
        Poem(id: 72, title: "除夜作", dynasty: "唐", author: "高适", lines: ["旅馆寒灯独不眠", "客心何事转凄然", "故乡今夜思千里", "愁鬓明朝又一年"]),
        Poem(id: 73, title: "田家元日", dynasty: "唐", author: "孟浩然", lines: ["昨夜斗回北", "今朝岁起东", "我年已强仕", "无禄尚忧农", "桑野就耕父", "荷锄随牧童", "田家占气候", "共说此年丰"]),
        Poem(id: 74, title: "正月十五夜", dynasty: "唐", author: "苏味道", lines: ["火树银花合", "星桥铁锁开", "暗尘随马去", "明月逐人来", "游伎皆秾李", "行歌尽落梅", "金吾不禁夜", "玉漏莫相催"]),
        Poem(id: 75, title: "元宵", dynasty: "明", author: "唐寅", lines: ["有灯无月不娱人", "有月无灯不算春", "春到人间人似玉", "灯烧月下月如银", "满街珠翠游村女", "沸地笙歌赛社神", "不展芳尊开口笑", "如何消得此良辰"]),
        Poem(id: 76, title: "上元夜", dynasty: "唐", author: "崔液", lines: ["玉漏银壶且莫催", "铁关金锁彻明开", "谁家见月能闲坐", "何处闻灯不看来"]),
        Poem(id: 77, title: "拜年", dynasty: "明", author: "文征明", lines: ["不求见面惟通谒", "名纸朝来满敝庐", "我亦随人投数纸", "世情嫌简不嫌虚"]),
        Poem(id: 78, title: "清明", dynasty: "唐", author: "杜牧", lines: ["清明时节雨纷纷", "路上行人欲断魂", "借问酒家何处有", "牧童遥指杏花村"]),
        Poem(id: 79, title: "寒食", dynasty: "唐", author: "韩翃", lines: ["春城无处不飞花", "寒食东风御柳斜", "日暮汉宫传蜡烛", "轻烟散入五侯家"]),
        Poem(id: 80, title: "清明夜", dynasty: "唐", author: "白居易", lines: ["好风胧月清明夜", "碧砌红轩刺史家", "独绕回廊行复歇", "遥听弦管暗看花"]),
        Poem(id: 81, title: "端午", dynasty: "唐", author: "文秀", lines: ["节分端午自谁言", "万古传闻为屈原", "堪笑楚江空渺渺", "不能洗得直臣冤"]),
        Poem(id: 82, title: "浣溪沙·端午", dynasty: "宋", author: "苏轼", lines: ["轻汗微微透碧纨", "明朝端午浴芳兰", "流香涨腻满晴川", "彩线轻缠红玉臂", "小符斜挂绿云鬟", "佳人相见一千年"]),
        Poem(id: 83, title: "乞巧", dynasty: "唐", author: "林杰", lines: ["七夕今宵看碧霄", "牵牛织女渡河桥", "家家乞巧望秋月", "穿尽红丝几万条"]),
        Poem(id: 84, title: "中秋月", dynasty: "宋", author: "苏轼", lines: ["暮云收尽溢清寒", "银汉无声转玉盘", "此生此夜不长好", "明月明年何处看"]),
        Poem(id: 85, title: "天竺寺八月十五日夜桂子", dynasty: "唐", author: "皮日休", lines: ["玉颗珊珊下月轮", "殿前拾得露华新", "至今不会天中事", "应是嫦娥掷与人"]),
        Poem(id: 86, title: "八月十五日夜湓亭望月", dynasty: "唐", author: "白居易", lines: ["昔年八月十五夜", "曲江池畔杏园边", "今年八月十五夜", "湓浦沙头水馆前", "西北望乡何处是", "东南见月几回圆", "昨风一吹无人会", "今夜清光似往年"]),
        Poem(id: 87, title: "九月九日忆山东兄弟", dynasty: "唐", author: "王维", lines: ["独在异乡为异客", "每逢佳节倍思亲", "遥知兄弟登高处", "遍插茱萸少一人"]),
        Poem(id: 88, title: "过故人庄", dynasty: "唐", author: "孟浩然", lines: ["故人具鸡黍", "邀我至田家", "绿树村边合", "青山郭外斜", "开轩面场圃", "把酒话桑麻", "待到重阳日", "还来就菊花"]),
        Poem(id: 89, title: "九日齐山登高", dynasty: "唐", author: "杜牧", lines: ["江涵秋影雁初飞", "与客携壶上翠微", "尘世难逢开口笑", "菊花须插满头归", "但将酩酊酬佳节", "不用登临恨落晖", "古往今来只如此", "牛山何必独沾衣"]),
        // 二十四节气
        Poem(id: 90, title: "咏柳", dynasty: "唐", author: "贺知章", lines: ["碧玉妆成一树高", "万条垂下绿丝绦", "不知细叶谁裁出", "二月春风似剪刀"]),
        Poem(id: 91, title: "惠崇春江晚景", dynasty: "宋", author: "苏轼", lines: ["竹外桃花三两枝", "春江水暖鸭先知", "蒌蒿满地芦芽短", "正是河豚欲上时"]),
        Poem(id: 92, title: "立春偶成", dynasty: "宋", author: "张栻", lines: ["律回岁晚冰霜少", "春到人间草木知", "便觉眼前生意满", "东风吹水绿参差"]),
        Poem(id: 93, title: "早春呈水部张十八员外", dynasty: "唐", author: "韩愈", lines: ["天街小雨润如酥", "草色遥看近却无", "最是一年春好处", "绝胜烟柳满皇都"]),
        Poem(id: 94, title: "村居", dynasty: "清", author: "高鼎", lines: ["草长莺飞二月天", "拂堤杨柳醉春烟", "儿童散学归来早", "忙趁东风放纸鸢"]),
        Poem(id: 95, title: "绝句二首·其一", dynasty: "唐", author: "杜甫", lines: ["迟日江山丽", "春风花草香", "泥融飞燕子", "沙暖睡鸳鸯"]),
        Poem(id: 96, title: "江畔独步寻花·其六", dynasty: "唐", author: "杜甫", lines: ["黄四娘家花满蹊", "千朵万朵压枝低", "留连戏蝶时时舞", "自在娇莺恰恰啼"]),
        Poem(id: 97, title: "雨晴", dynasty: "唐", author: "王驾", lines: ["雨前初见花间蕊", "雨后全无叶底花", "蜂蝶纷纷过墙去", "却疑春色在邻家"]),
        Poem(id: 98, title: "小池", dynasty: "宋", author: "杨万里", lines: ["泉眼无声惜细流", "树阴照水爱晴柔", "小荷才露尖尖角", "早有蜻蜓立上头"]),
        Poem(id: 99, title: "客中初夏", dynasty: "宋", author: "司马光", lines: ["四月清和雨乍晴", "南山当户转分明", "更无柳絮因风起", "惟有葵花向日倾"]),
        Poem(id: 100, title: "晓出净慈寺送林子方", dynasty: "宋", author: "杨万里", lines: ["毕竟西湖六月中", "风光不与四时同", "接天莲叶无穷碧", "映日荷花别样红"]),
        Poem(id: 101, title: "纳凉", dynasty: "宋", author: "秦观", lines: ["携杖来追柳外凉", "画桥南畔倚胡床", "月明船笛参差起", "风定池莲自在香"]),
        Poem(id: 102, title: "山亭夏日", dynasty: "唐", author: "高骈", lines: ["绿树阴浓夏日长", "楼台倒影入池塘", "水晶帘动微风起", "满架蔷薇一院香"]),
        Poem(id: 103, title: "立秋", dynasty: "宋", author: "刘翰", lines: ["乳鸦啼散玉屏空", "一枕新凉一扇风", "睡起秋声无觅处", "满阶梧叶月明中"]),
        Poem(id: 104, title: "蒹葭", dynasty: "先秦", author: "佚名", lines: ["蒹葭苍苍", "白露为霜", "所谓伊人", "在水一方", "溯洄从之", "道阻且长", "溯游从之", "宛在水中央"]),
        Poem(id: 105, title: "立冬", dynasty: "唐", author: "李白", lines: ["冻笔新诗懒写", "寒炉美酒时温", "醉看墨花月白", "恍疑雪满前村"]),
        Poem(id: 106, title: "别董大", dynasty: "唐", author: "高适", lines: ["千里黄云白日曛", "北风吹雁雪纷纷", "莫愁前路无知己", "天下谁人不识君"]),
        Poem(id: 107, title: "塞下曲·其三", dynasty: "唐", author: "卢纶", lines: ["月黑雁飞高", "单于夜遁逃", "欲将轻骑逐", "大雪满弓刀"]),
        Poem(id: 108, title: "冬至", dynasty: "唐", author: "杜甫", lines: ["年年至日长为客", "忽忽穷愁泥杀人", "江上形容吾独老", "天边风俗自相亲", "杖藜雪后临丹壑", "鸣玉朝来散紫宸", "心折此时无一寸", "路迷何处见三秦"]),
        Poem(id: 109, title: "小至", dynasty: "唐", author: "杜甫", lines: ["天时人事日相催", "冬至阳生春又来", "刺绣五纹添弱线", "吹葭六琯动浮灰", "岸容待腊将舒柳", "山意冲寒欲放梅", "云物不殊乡国异", "教儿且覆掌中杯"]),
        Poem(id: 110, title: "大寒出江陵西门", dynasty: "宋", author: "陆游", lines: ["平明羸马出西门", "淡日寒云久吐吞", "醉面冲风惊易醒", "重裘藏手取微温", "纷纷狐兔投深莽", "点点牛羊散远村", "不为山川多感慨", "岁穷游子自消魂"]),
        Poem(id: 111, title: "二月二日", dynasty: "唐", author: "白居易", lines: ["二月二日新雨晴", "草芽菜甲一时生", "轻衫细马春年少", "十字津头一字行"]),
        Poem(id: 112, title: "腊日", dynasty: "唐", author: "杜甫", lines: ["腊日常年暖尚遥", "今年腊日冻全消", "侵陵雪色还萱草", "漏泄春光有柳条", "纵酒欲谋良夜醉", "还家初散紫宸朝", "口脂面药随恩泽", "翠管银罂下九霄"]),
        Poem(id: 113, title: "四时田园杂兴·其三十一", dynasty: "宋", author: "范成大", lines: ["昼出耘田夜绩麻", "村庄儿女各当家", "童孙未解供耕织", "也傍桑阴学种瓜"]),
        Poem(id: 114, title: "鹊桥仙·纤云弄巧", dynasty: "宋", author: "秦观", lines: ["纤云弄巧", "飞星传恨", "银汉迢迢暗度", "金风玉露一相逢", "便胜却人间无数", "柔情似水", "佳期如梦", "忍顾鹊桥归路", "两情若是久长时", "又岂在朝朝暮暮"]),
        Poem(id: 115, title: "醉花阴·薄雾浓云愁永昼", dynasty: "宋", author: "李清照", lines: ["薄雾浓云愁永昼", "瑞脑销金兽", "佳节又重阳", "玉枕纱厨", "半夜凉初透", "东篱把酒黄昏后", "有暗香盈袖", "莫道不销魂", "帘卷西风", "人比黄花瘦"]),
    ]

    static let ids: [Int] = all.map(\.id)

    private static let byIdMap: [Int: Poem] = Dictionary(uniqueKeysWithValues: all.map { ($0.id, $0) })

    static func byId(_ id: Int) -> Poem? { byIdMap[id] }

    /// Deterministic fallback: a stable poem per calendar day that cycles through the whole library.
    static func fallback(year: Int, month: Int, day: Int) -> Poem {
        let count = all.count
        let number = ChineseCalendar.dayNumber(year: year, month: month, day: day)
        return all[((number % count) + count) % count]
    }

    /// Occasion key (see ChineseCalendar) -> related poem ids, preferred on that day.
    private static let occasionPoems: [String: [Int]] = [
        "春节": [71, 73, 77],
        "除夕": [72],
        "元宵": [67, 74, 75, 76],
        "龙抬头": [111],
        "清明": [78, 79, 80],
        "端午": [81, 82],
        "七夕": [32, 83, 114],
        "中秋": [41, 44, 57, 84, 85, 86],
        "重阳": [87, 88, 89, 115],
        "腊八": [112],
        "小寒": [8, 27, 54],
        "大寒": [27, 54, 110],
        "立春": [36, 56, 90, 91, 92],
        "雨水": [59, 70, 93],
        "惊蛰": [2, 6],
        "春分": [42, 94, 95, 96],
        "谷雨": [97],
        "立夏": [98, 99],
        "小满": [113],
        "芒种": [53],
        "夏至": [55, 100],
        "小暑": [65],
        "大暑": [101, 102],
        "立秋": [103],
        "处暑": [58, 69],
        "白露": [60, 104],
        "秋分": [37, 39],
        "寒露": [23, 51],
        "霜降": [30, 31, 43, 50],
        "立冬": [18, 105],
        "小雪": [26, 29],
        "大雪": [14, 19, 20, 106, 107],
        "冬至": [52, 108, 109],
    ]

    static func poemsForOccasion(_ key: String) -> [Int] { occasionPoems[key] ?? [] }

    static func preferredPoemIds(year: Int, month: Int, day: Int) -> Set<Int> {
        Set(ChineseCalendar.occasionsOf(year: year, month: month, day: day).flatMap { poemsForOccasion($0.key) })
    }

    static func preferredPoemIds(for date: Date, calendar: Calendar = .current) -> Set<Int> {
        let c = calendar.dateComponents([.year, .month, .day], from: date)
        guard let year = c.year, let month = c.month, let day = c.day else { return [] }
        return preferredPoemIds(year: year, month: month, day: day)
    }
}
