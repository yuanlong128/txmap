package com.xingkongweilai.txmap.ui.main.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import com.xingkongweilai.txmap.R
import com.xingkongweilai.txmap.ui.main.activity.SceneryDetailActivity
import com.xingkongweilai.txmap.databinding.FragmentNearlyListBinding
import com.xingkongweilai.txmap.ui.main.adapter.SceneryAdapter

data class SceneryItem(
    val name: String,
    val desc: String,
    val rating: Float,
    val xingcheng: String,
    val zhusu: String,
    val imageRes: Int // 改为本地图片资源
)

private const val SHOW_TYPE = "type"
private const val LATLON = "latlon"

class NearlyListTwoFragment : Fragment() {

    private lateinit var binding: FragmentNearlyListBinding
    private val sceneryList = mutableListOf<SceneryItem>()
    private lateinit var sceneryAdapter: SceneryAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentNearlyListBinding.inflate(inflater, container, false)
        initList()
        loadFixedData()
        return binding.root
    }

    private fun initList() {
        sceneryAdapter = SceneryAdapter(
            requireContext(),
            sceneryList
        ) { position ->
            val item = sceneryList[position]
            val intent = Intent(requireContext(), SceneryDetailActivity::class.java)
            intent.putExtra("name", item.name)
            intent.putExtra("xingcheng", item.xingcheng)
            intent.putExtra("zhusu", item.zhusu)
            intent.putExtra("imageRes", item.imageRes) // 传图片
            startActivity(intent)
        }

        binding.rvList.layoutManager = GridLayoutManager(context, 1)
        binding.rvList.adapter = sceneryAdapter
    }

    private fun loadFixedData() {
        sceneryList.clear()
        val data = listOf(
            SceneryItem(
                "雁栖湖西山步道",
                "一边是碧波荡漾的湖水，一边是郁葱的山峦，呼吸间都是清新自然味道。",
                4.7f,
                """
09:30 抵达P5停车场，停车方便
10:00 从2号口上山，轻松徒步，沿途观景拍照
11:00 到达观景台，俯瞰雁栖湖全景
12:00 从3号口下山，路线平缓不累
13:30 环湖骑行，欣赏湖光山色
15:00 休息补给，体验周边农家小吃
15:30 结束行程，舒适返程
                """.trimIndent(),
                """
【高端住宿】
1. 雁栖酒店（凯宾斯基）
   湖景房、中式园林、APEC会址、游艇码头

【性价比民宿】
2. 花筑·凤栖别院民宿
   临湖庭院、落地窗、可烧烤、宠物友好

【舒适酒店】
3. 怀柔雅乐轩酒店
   亲子房、泳池、儿童中心、出行方便
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_55
            ),
            SceneryItem(
                "故宫博物院",
                "明清两代皇家宫殿，红墙黄瓦间藏着六百年的历史与辉煌。",
                4.8f,
                """
08:30 午门检票入园
09:00 中轴线游览：太和殿、中和殿、保和殿
10:30 东六宫参观
12:00 珍宝馆、钟表馆
13:30 御花园休息
14:30 神武门出园
15:00 景山公园俯瞰故宫全景
                """.trimIndent(),
                """
【高端】
1. 北京王府半岛酒店
   百年奢华、中式庭院、管家服务

【精品民宿】
2. 花筑·故宫小院民宿
   四合院风格、闹中取静、步行5分钟到故宫

【便捷】
3. 前门大街全季酒店
   逛吃便利、地铁方便
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_57
            ),
            SceneryItem(
                "八达岭长城",
                "万里长城的精华段，蜿蜒于崇山峻岭之间，气势磅礴。",
                4.8f,
                """
08:00 从市区出发
09:30 抵达长城，北楼入口登城
10:30 徒步至北八楼
12:00 下山用餐
13:30 参观长城博物馆
14:30 返程
                """.trimIndent(),
                """
1. 金隅八达岭皇冠假日酒店
   温泉酒店、环境舒适
2. 北京世园凯悦酒店
   高端品牌、服务优质
3. 长城脚下农家民宿
   体验本地生活、价格实惠
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_56
            ),
            SceneryItem(
                "颐和园",
                "皇家园林的巅峰之作，昆明湖、万寿山、长廊，一步一景皆是江南。",
                4.6f,
                """
09:00 北宫门入园
09:30 苏州街、四大部洲
11:00 长廊、排云殿
12:30 昆明湖泛舟
14:00 十七孔桥、南湖岛
15:30 东宫门出园
                """.trimIndent(),
                """
1. 颐和安缦酒店
   颐和园旁、私享园林、顶级体验
2. 北京西苑饭店
   地铁旁、出行方便
3. 颐和园如家酒店
   性价比高、干净整洁
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_60
            ),
            SceneryItem(
                "天坛公园",
                "明清皇家祭天圣地，祈年殿、圜丘、回音壁，尽显天人合一。",
                4.6f,
                """
08:30 南门入园
09:00 圜丘、回音壁
10:00 祈年殿
11:30 斋宫
12:30 北门出园
13:00 前门大街逛吃
                """.trimIndent(),
                """
1. 北京新世界酒店
   步行10分钟、高端舒适
2. 前门大街全季
   逛吃方便、位置核心
3. 天坛家庭民宿
   温馨舒适、适合亲子
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_59
            ),
            SceneryItem(
                "圆明园遗址公园",
                "万园之园的残垣断壁，铭记历史，感受曾经的辉煌与沧桑。",
                4.4f,
                """
09:00 南门入园
09:30 西洋楼遗址
11:00 绮春园
12:30 长春园
14:00 全景模型馆
15:30 出园
                """.trimIndent(),
                """
1. 清华大学近春园宾馆
   校园内、环境清幽
2. 五道口全季酒店
   地铁方便、餐饮多
3. 圆明园快捷酒店
   平价干净、出行便捷
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_61
            ),
            SceneryItem(
                "鸟巢",
                "2008年奥运主体育场，钢结构编织的鸟巢造型，现代建筑的经典之作。",
                4.3f,
                """
10:00 入场参观
10:30 场内贵宾区
11:30 顶层观光台
12:30 奥林匹克公园
14:00 科技馆（可选）
                """.trimIndent(),
                """
1. 北辰洲际酒店
   鸟巢旁、俯瞰场馆
2. 亚朵酒店（鸟巢店）
   舒适干净、性价比高
3. 奥体中心民宿
   温馨方便、适合年轻人
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_58
            ),
            SceneryItem(
                "水立方",
                "国家游泳中心，膜结构建筑的奇迹，蓝色泡泡墙如梦似幻。",
                4.3f,
                """
14:00 入场
14:30 泳池区域
15:30 膜结构体验区
16:30 奥林匹克公园夜景
                """.trimIndent(),
                """
1. 盘古七星酒店
   高端观景房
2. 水立方如家酒店
   平价舒适
3. 奥林匹克民宿
   年轻人喜欢
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_54
            ),
            SceneryItem(
                "南锣鼓巷",
                "北京最古老的街区之一，胡同里藏着老北京的烟火气与文艺小店。",
                4.2f,
                """
10:00 北口进入
10:30 文创小店、文艺打卡
12:00 胡同美食
14:00 烟袋斜街
15:00 什刹海散步
                """.trimIndent(),
                """
1. 南锣鼓巷四合院民宿
   老北京风情
2. 鼓楼全季酒店
   位置方便
3. 胡同小客栈
   文艺温馨
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_64
            ),
            SceneryItem(
                "什刹海",
                "老北京的“海”，胡同、酒吧、四合院，慢下来感受京城的温柔。",
                4.5f,
                """
15:00 银锭桥
15:30 烟袋斜街
16:30 后海酒吧街
18:00 烤肉季晚餐
19:30 夜景散步
                """.trimIndent(),
                """
1. 什刹海皮影文化酒店
2. 华尔道夫胡同四合院
3. 后海民宿
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_65
            ),
            SceneryItem(
                "雍和宫",
                "藏传佛教格鲁派寺院，红墙金瓦，香火鼎盛，祈福圣地。",
                4.7f,
                """
09:00 入园
09:30 天王殿、雍和宫
11:00 法轮殿、万福阁
12:00 五道营胡同午餐
                """.trimIndent(),
                """
1. 雍和宫精品民宿
2. 全季酒店（雍和宫店）
3. 胡同禅意客栈
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_67
            ),
            SceneryItem(
                "景山公园",
                "北京中轴线最高点，俯瞰故宫全景，京城尽收眼底。",
                4.5f,
                """
16:00 入园
16:30 万春亭
17:00 俯瞰故宫全景
18:00 日落美景
                """.trimIndent(),
                """
1. 王府井希尔顿
2. 故宫周边民宿
3. 市中心便捷酒店
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_62
            ),
            SceneryItem(
                "香山公园",
                "北京赏秋胜地，红叶满山，登高望远，京城秋色尽收眼底。",
                4.4f,
                """
08:00 东门入园
09:00 玉华岫
11:00 香炉峰
12:30 碧云寺
14:00 返程
                """.trimIndent(),
                """
1. 香山饭店
2. 山间民宿
3. 香山全季酒店
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_66
            ),
            SceneryItem(
                "慕田峪长城",
                "长城的精华段，植被覆盖率高，敌楼密集，风景秀丽。",
                4.8f,
                """
08:00 出发
09:30 缆车登城
11:00 14号敌楼
12:30 下山午餐
14:00 返程
                """.trimIndent(),
                """
1. 慕田峪长城酒店
2. 怀柔凯悦酒店
3. 长城脚下民宿
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_63
            ),
            SceneryItem(
                "明十三陵",
                "明朝十三位皇帝的陵寝群，规模宏大，历史厚重。",
                4.3f,
                """
09:00 长陵
11:00 定陵地下宫殿
12:30 昭陵
14:00 返程
                """.trimIndent(),
                """
1. 十三陵水库民宿
2. 昌平福鹏喜来登
3. 景区快捷酒店
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_53
            ),
            SceneryItem(
                "雁栖湖",
                "京郊明珠，湖光山色，水上项目丰富，亲子游好去处。",
                4.6f,
                """
09:00 入园
09:30 游船
11:00 水上项目
12:30 农家午餐
14:00 环湖骑行
                """.trimIndent(),
                """
1. 日出东方凯宾斯基
2. 雁栖湖花筑民宿
3. 亲子主题酒店
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_70
            ),
            SceneryItem(
                "古北水镇",
                "北方乌镇，司马台长城脚下的水乡，夜景绝美。",
                4.7f,
                """
14:00 入园
15:00 司马小烧酒坊
17:00 司马台长城
19:00 夜景+无人机表演
                """.trimIndent(),
                """
1. 古北水镇大酒店
2. 乌镇会精品酒店
3. 水镇特色民宿
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_69
            ),
            SceneryItem(
                "玉渊潭公园",
                "北京赏樱胜地，春日樱花漫天，湖光山色，休闲好去处。",
                4.2f,
                """
09:00 东门
09:30 樱花园
11:00 昆明湖
12:30 世纪坛
                """.trimIndent(),
                """
1. 钓鱼台国宾馆
2. 玉渊潭全季
3. 市区便捷酒店
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_71
            ),
            SceneryItem(
                "北海公园",
                "让我们荡起双桨的发源地，白塔、琼华岛，皇家园林的经典。",
                4.5f,
                """
09:00 南门
09:30 琼华岛、白塔
11:00 九龙壁
12:30 五龙亭
14:00 什刹海
                """.trimIndent(),
                """
1. 北海宾馆
2. 四合院民宿
3. 市中心连锁酒店
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_68
            ),
            SceneryItem(
                "北京动物园",
                "中国开放最早的动物园，国宝熊猫，亲子游必去。",
                4.4f,
                """
09:00 入园
09:30 熊猫馆
11:00 狮虎山、猴山
12:30 海洋馆
                """.trimIndent(),
                """
1. 动物园全季
2. 西苑饭店
3. 亲子主题酒店
                """.trimIndent(),
                imageRes = R.mipmap.ic_gddt_72
            )
        )

        sceneryList.addAll(data)
        sceneryAdapter.notifyDataSetChanged()
    }

    companion object {
        @JvmStatic
        fun newInstance(param1: String, param2: String) =
            NearlyListTwoFragment().apply {
                arguments = Bundle().apply {
                    putString(SHOW_TYPE, param1)
                    putString(LATLON, param2)
                }
            }
    }
}