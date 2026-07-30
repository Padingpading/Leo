package com.leo.admin.config;

import com.leo.admin.entity.AgentPageConfig;
import com.leo.admin.entity.CodeStandard;
import com.leo.admin.entity.CodeStandardItem;
import com.leo.admin.repository.AgentPageConfigRepository;
import com.leo.admin.repository.CodeStandardItemRepository;
import com.leo.admin.repository.CodeStandardRepository;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 按 AGENTS.md 层级导入：
 * ## 一级 → agent_page_configs（页面配置）
 * ### 二级 → code_standards（规范配置）
 * 三级索引项 → code_standard_items（配置项，存具体内容）
 *
 * 特殊：## 索引 的二级是各个具体索引；其下原则/工具速查/禁止/索引项(格式) 为三级内容。
 * 原则 / 工具速查 / 禁止：### 为二级，三级「索引项」为具体正文。
 */
@Component
@RequiredArgsConstructor
public class AgentsGuideImporter {

    private final AgentPageConfigRepository agentPageConfigRepository;
    private final CodeStandardRepository codeStandardRepository;
    private final CodeStandardItemRepository codeStandardItemRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public int reimport() {
        codeStandardItemRepository.deleteAllInBatch();
        codeStandardRepository.deleteAllInBatch();
        agentPageConfigRepository.deleteAllInBatch();
        dropLegacyStyleConfigsTable();

        int pageOrder = 1;
        int standardOrder = 1;
        int[] itemOrd = new int[]{1};

        // —— ## 原则 ——
        Integer pagePrinciple = saveAgent(pageOrder++, "原则", "", false);
        Integer stdPrinciple = saveStandard(standardOrder++, "原则", "### 原则", pagePrinciple);
        saveItem(stdPrinciple, "索引项", joinLines(
                "1. 过程式写业务；中文短注释分段；不过度抽象。",
                "2. 异常路径提前 return：空列表 / true / false / null。",
                "3. 对象用 new + setter；依赖用字段 @Autowired；模型用 @Data，业务类用 @Slf4j。",
                "4. 日志统一：[[类名.方法名]] 中文说明 key:{}，对象用 JSON.toJSONString。",
                "5. 分层清晰：接口层薄、编排层厚、数据层只做 CRUD；定时入口与业务逻辑分离。"
        ), itemOrd[0]++);

        // —— ## 工具速查 ——
        Integer pageTools = saveAgent(pageOrder++, "工具速查", "", false);
        Integer stdTools = saveStandard(standardOrder++, "工具速查", "### 工具速查", pageTools);
        saveItem(stdTools, "索引项", joinLines(
                "对象判空/比较 | Objects.isNull / nonNull / equals",
                "字符串 | StringUtils.hasText / isEmpty，或 StringUtil.isNotBlank / isEmpty",
                "集合 | CollUtil.isEmpty / isNotEmpty；新建 Lists.newArrayList()",
                "空安全流 | Optional.ofNullable(x).orElse(Lists.newArrayList()).stream()...Collectors.toList()",
                "JSON | com.alibaba.fastjson2.JSON",
                "日期 | DateUtil.format / parse；当前时间 new Date()",
                "断言 | checkArgument(条件, \"中文\")",
                "业务失败 | throw new BusinessException(\"中文\")",
                "接口成功 | Result.success(data)（数据字段名 content）",
                "数据库条件 | LambdaQueryWrapper / LambdaUpdateWrapper；有效数据 status=0；单条 last(\"limit 1\")",
                "分布式锁 | tryLock(等待, 租约, MILLISECONDS)，finally 中解锁"
        ), itemOrd[0]++);

        // —— ## 禁止 ——
        Integer pageBan = saveAgent(pageOrder++, "禁止", "", false);
        Integer stdBan = saveStandard(standardOrder++, "禁止", "### 禁止", pageBan);
        saveItem(stdBan, "索引项", joinLines(
                "@Builder、构造器注入",
                "新代码用 == null、Objects.requireNonNull、stream.toList()",
                "查询返回 null 列表；日志无 [[ ]] 或不序列化对象",
                "接口层 / 定时入口塞重业务",
                "出站调用直接抛业务异常给调用方（应吞异常并返回默认值）",
                "硬编码缓存 key（用常量 + String.format）"
        ), itemOrd[0]++);

        // —— ## 索引（配置内容留空，具体索引在规范配置二级）——
        Integer pageIndex = saveAgent(pageOrder++, "索引", "", true);

        // ### 具体索引(...) → 二级；原则/工具速查/禁止/索引项(格式) → 三级
        standardOrder = importConcreteIndex(standardOrder, itemOrd, pageIndex, "定时任务入口",
                "调度壳，只调业务",
                "类只做入口：打日志 → 调业务 → 返回成功/失败；业务放编排或任务逻辑类。",
                "@Component @Slf4j @XxlJob ReturnT",
                "入口类写大段业务；使用 @Scheduled（本库统一用 XXL-Job）",
                ""
                        + "@Component\n"
                        + "@Slf4j\n"
                        + "public class XxxJob {\n"
                        + "    @Autowired\n"
                        + "    private XxxService xxxService;\n\n"
                        + "    @XxlJob(\"xxxJob\")\n"
                        + "    public ReturnT xxxJob(String param) {\n"
                        + "        log.info(\"[[xxxJob]] 任务开始,参数:{}\", param);\n"
                        + "        xxxService.exec(param);\n"
                        + "        log.info(\"[[xxxJob]] 任务执行结束\");\n"
                        + "        return ReturnT.SUCCESS;\n"
                        + "    }\n"
                        + "}");

        standardOrder = importConcreteIndex(standardOrder, itemOrd, pageIndex, "业务编排",
                "多服务协作、锁、流程",
                "跨表/跨服务流程放这里；步骤注释清晰；失败提前返回或抛业务异常。",
                "@Component/@Service + @Slf4j；Objects/CollUtil/Lists；需要时加锁",
                "直接依赖 Mapper；用 Builder 拼对象",
                ""
                        + "@Component\n"
                        + "@Slf4j\n"
                        + "public class XxxBizService {\n"
                        + "    @Autowired\n"
                        + "    private XxxService xxxService;\n\n"
                        + "    public List<XxxVO> dispatch(String id) {\n"
                        + "        XxxDO data = xxxService.findById(id);\n"
                        + "        if (Objects.isNull(data)) {\n"
                        + "            return Lists.newArrayList();\n"
                        + "        }\n"
                        + "        log.info(\"[[XxxBizService.dispatch]] 开始 data:{}\", JSON.toJSONString(data));\n"
                        + "        //步骤：校验 → 处理 → 组装\n"
                        + "        XxxVO resp = new XxxVO();\n"
                        + "        resp.setId(data.getId());\n"
                        + "        return Lists.newArrayList(resp);\n"
                        + "    }\n"
                        + "}");

        standardOrder = importConcreteIndex(standardOrder, itemOrd, pageIndex, "后台编排",
                "管理端 CRUD 组装",
                "管理端：校验入参 → 查重/查存在 → 写库；DO 转 VO 用私有方法。",
                "@Service；checkArgument / BusinessException；分页参数兜底",
                "把 Mapper 暴露给接口层",
                ""
                        + "@Service\n"
                        + "public class XxxManage {\n"
                        + "    @Autowired\n"
                        + "    private XxxService xxxService;\n\n"
                        + "    public Boolean create(XxxCreateReq req) {\n"
                        + "        checkArgument(StringUtil.isNotBlank(req.getName()), \"名称不能为空\");\n"
                        + "        XxxDO row = new XxxDO();\n"
                        + "        row.setName(req.getName().trim());\n"
                        + "        row.setStatus(0);\n"
                        + "        row.setCreateTime(new Date());\n"
                        + "        return xxxService.save(row);\n"
                        + "    }\n"
                        + "}");

        standardOrder = importConcreteIndex(standardOrder, itemOrd, pageIndex, "数据服务",
                "单表查询更新",
                "单实体 CRUD；接口 + *ServiceImpl；有效数据带 status=0。",
                "LambdaQueryWrapper / LambdaUpdateWrapper；更新时按字段 if 再 set",
                "在数据服务里做跨域编排",
                ""
                        + "public interface XxxService extends SuperService<XxxDO> {\n"
                        + "    XxxDO findByBizId(String bizId);\n"
                        + "}\n\n"
                        + "@Service\n"
                        + "public class XxxServiceImpl extends SuperServiceImpl<XxxMapper, XxxDO> implements XxxService {\n"
                        + "    @Override\n"
                        + "    public XxxDO findByBizId(String bizId) {\n"
                        + "        return this.getOne(new LambdaQueryWrapper<XxxDO>()\n"
                        + "                .eq(XxxDO::getBizId, bizId)\n"
                        + "                .eq(XxxDO::getStatus, 0)\n"
                        + "                .last(\"limit 1\"));\n"
                        + "    }\n"
                        + "}");

        standardOrder = importConcreteIndex(standardOrder, itemOrd, pageIndex, "数据模型与 Mapper",
                "DO / Mapper / 必要时 XML",
                "实体后缀 DO；Mapper 继承基类；简单条件用 Wrapper，复杂才写 XML。",
                "@TableName @TableId @Data；软删 status",
                "实体用 Builder；简单查询硬写 XML",
                ""
                        + "@TableName(\"xxx_table\")\n"
                        + "@Data\n"
                        + "public class XxxDO {\n"
                        + "    @TableId(type = IdType.AUTO)\n"
                        + "    private Long id;\n"
                        + "    private String bizId;\n"
                        + "    private Integer status;\n"
                        + "    private Date createTime;\n"
                        + "}\n\n"
                        + "public interface XxxMapper extends SuperMapper<XxxDO> {\n"
                        + "}");

        standardOrder = importConcreteIndex(standardOrder, itemOrd, pageIndex, "接口层",
                "Controller 薄封装",
                "Controller 一行委托；统一 Result.success；Swagger 中文摘要。",
                "@RestController @RequestMapping @Operation；常用 @SignRequired(required = false)",
                "接口层 catch 业务异常、写编排",
                ""
                        + "@SignRequired(required = false)\n"
                        + "@RestController\n"
                        + "@RequestMapping(\"/api/xxx\")\n"
                        + "@Tag(name = \"XXX\", description = \"XXX\")\n"
                        + "public class XxxController {\n"
                        + "    @Autowired\n"
                        + "    private XxxBizService xxxBizService;\n\n"
                        + "    @PostMapping(\"/detail\")\n"
                        + "    @Operation(summary = \"查询详情\", description = \"查询详情\")\n"
                        + "    public Result<XxxVO> detail(@RequestBody XxxReq req) {\n"
                        + "        return Result.success(xxxBizService.detail(req));\n"
                        + "    }\n"
                        + "}");

        standardOrder = importConcreteIndex(standardOrder, itemOrd, pageIndex, "出站调用",
                "HTTP/RPC Client",
                "外部 HTTP/RPC 封装在 Client；失败记日志并返回 null/false，不向上抛业务异常。",
                "@Component @Slf4j；统一 RPC 客户端；入参出参打 JSON 日志",
                "Client 内抛 BusinessException",
                ""
                        + "@Component\n"
                        + "@Slf4j\n"
                        + "public class XxxClient {\n"
                        + "    @Autowired\n"
                        + "    private GenericRpcClient genericRpcClient;\n\n"
                        + "    public Boolean call(XxxDTO dto) {\n"
                        + "        try {\n"
                        + "            XxxReq req = new XxxReq();\n"
                        + "            req.setRequestData(JSON.toJSONString(dto));\n"
                        + "            Result result = genericRpcClient.callThirdPartyApi(url, \"POST\", timeout, req, Result.class);\n"
                        + "            log.info(\"[[XxxClient.call]] 调用 req:{},resp:{}\", JSON.toJSONString(req), JSON.toJSONString(result));\n"
                        + "            if (Objects.nonNull(result) && result.isSuccess()) {\n"
                        + "                return true;\n"
                        + "            }\n"
                        + "            return false;\n"
                        + "        } catch (Exception e) {\n"
                        + "            log.error(\"[[XxxClient.call]] 异常 req:{}\", JSON.toJSONString(dto), e);\n"
                        + "        }\n"
                        + "        return false;\n"
                        + "    }\n"
                        + "}");

        standardOrder = importConcreteIndex(standardOrder, itemOrd, pageIndex, "渠道适配",
                "三方平台接入写法",
                "入站回调、出站拼装、解析转换分开；入参用断言校验。",
                "@Component；checkArgument；new + setter 落库或组装返回",
                "多种职责堆在一个类里且无分层",
                ""
                        + "@Component\n"
                        + "@Slf4j\n"
                        + "public class XxxChannelService {\n"
                        + "    public Boolean save(XxxChannelReq req) {\n"
                        + "        checkArgument(StringUtil.isNotBlank(req.getBizId()), \"bizId不能为空\");\n"
                        + "        XxxDO row = new XxxDO();\n"
                        + "        row.setBizId(req.getBizId());\n"
                        + "        return xxxService.save(row);\n"
                        + "    }\n"
                        + "}");

        standardOrder = importConcreteIndex(standardOrder, itemOrd, pageIndex, "过滤器与处理器",
                "Filter / Handler / Process",
                "过滤返回通过/不通过结果，不抛异常；处理器按类型扩展；策略类用组件注册。",
                "doFilter → pass/fail；@Component(\"类型名\") 按类型路由",
                "用抛异常代替过滤失败",
                ""
                        + "@Component\n"
                        + "@Slf4j\n"
                        + "public class XxxMatchFilter implements XxxFilter {\n"
                        + "    @Override\n"
                        + "    public MatchFilterResult doFilter(XxxContext context) {\n"
                        + "        MatchFilterResult result = judge(context);\n"
                        + "        if (!result.isPass()) {\n"
                        + "            log.info(\"[[XxxMatchFilter]] 未命中 req:{}\", context.getBizId());\n"
                        + "        }\n"
                        + "        return result;\n"
                        + "    }\n"
                        + "}");

        standardOrder = importConcreteIndex(standardOrder, itemOrd, pageIndex, "缓存与锁",
                "Redis Key、Redisson",
                "Key 放常量类；锁必须 try/finally 释放；抢锁失败返回默认值或抛业务异常（按场景统一）。",
                "String.format(XxxRedisKey.XXX, id)；RLock.tryLock",
                "魔法字符串当 key；不解锁",
                ""
                        + "String key = String.format(XxxRedisKey.LOCK, bizId);\n"
                        + "RLock lock = redisson.getLock(key);\n"
                        + "try {\n"
                        + "    if (!lock.tryLock(3L, 5000L, TimeUnit.MILLISECONDS)) {\n"
                        + "        throw new BusinessException(\"获取锁失败\");\n"
                        + "    }\n"
                        + "    // 临界区\n"
                        + "} finally {\n"
                        + "    if (lock.isHeldByCurrentThread()) {\n"
                        + "        lock.unlock();\n"
                        + "    }\n"
                        + "}");

        standardOrder = importConcreteIndex(standardOrder, itemOrd, pageIndex, "入参出参模型",
                "Req / VO / DTO",
                "请求 *Req，响应 *VO，传输 *DTO，表实体 *DO；API 字段加中文 @Schema。",
                "@Data；日期格式注解按需",
                "Builder；Req/VO 职责混用",
                ""
                        + "@Data\n"
                        + "public class XxxReq {\n"
                        + "    @Schema(description = \"业务id\")\n"
                        + "    private String bizId;\n"
                        + "}\n\n"
                        + "@Data\n"
                        + "public class XxxVO {\n"
                        + "    private String bizId;\n"
                        + "    private String status;\n"
                        + "}");

        standardOrder = importConcreteIndex(standardOrder, itemOrd, pageIndex, "枚举与常量",
                "枚举字段、常量类",
                "枚举带 code/desc（及说明）和静态查找；业务比较用 Objects.equals 与 getDesc()/getCode()。",
                "常量类按域拆分；Redis key 模板含 %s",
                "用枚举下标做分支",
                ""
                        + "public enum XxxStatusEnum {\n"
                        + "    INIT(0, \"INIT\", \"初始化\"),\n"
                        + "    DONE(1, \"DONE\", \"完成\");\n"
                        + "    public final Integer code;\n"
                        + "    public final String desc;\n"
                        + "    public final String msg;\n"
                        + "}");

        standardOrder = importConcreteIndex(standardOrder, itemOrd, pageIndex, "配置类",
                "Properties 绑定",
                "用 @ConfigurationProperties 绑定；字段给默认值；需要热更新加刷新作用域。",
                "@Data @Component @ConfigurationProperties(prefix=\"xxx\")",
                "配置类塞业务方法",
                ""
                        + "@Data\n"
                        + "@Component\n"
                        + "@ConfigurationProperties(prefix = \"xxx\")\n"
                        + "public class XxxProperties {\n"
                        + "    private boolean enabled = true;\n"
                        + "    private String baseUrl;\n"
                        + "    private int timeoutMs = 60000;\n"
                        + "}");

        standardOrder = importConcreteIndex(standardOrder, itemOrd, pageIndex, "异常与返回体",
                "BusinessException、Result",
                "业务失败抛中文 BusinessException；接口成功用 Result.success；参数非法用断言或校验注解。",
                "全局异常处理统一转 Result",
                "接口层吞掉业务异常后返回含糊成功",
                ""
                        + "if (Objects.isNull(data)) {\n"
                        + "    throw new BusinessException(\"数据不存在\");\n"
                        + "}\n"
                        + "return Result.success(vo);");

        importConcreteIndex(standardOrder, itemOrd, pageIndex, "鉴权注解",
                "签名 / 登录相关注解用法",
                "类或方法上声明是否校验签名；管理端登录与接口签名分开。",
                "@SignRequired(required = false) 表示跳过签名（按现网习惯）",
                "在业务代码里重复实现签名逻辑",
                ""
                        + "@SignRequired(required = false)\n"
                        + "@RestController\n"
                        + "@RequestMapping(\"/api/xxx\")\n"
                        + "public class XxxController {\n"
                        + "}");

        return (int) (agentPageConfigRepository.count()
                + codeStandardRepository.count()
                + codeStandardItemRepository.count());
    }

    private void dropLegacyStyleConfigsTable() {
        try {
            entityManager.createNativeQuery("DROP TABLE IF EXISTS style_configs").executeUpdate();
        } catch (Exception ignored) {
            // ignore
        }
    }

    private int importConcreteIndex(
            int standardOrder,
            int[] itemOrd,
            Integer pageIndexId,
            String indexName,
            String indexDesc,
            String principle,
            String tools,
            String bans,
            String sample
    ) {
        Integer standardId = saveStandard(
                standardOrder,
                indexName,
                "具体索引(" + indexName + ") · " + indexDesc,
                pageIndexId
        );
        saveItem(standardId, "原则", principle, itemOrd[0]++);
        saveItem(standardId, "工具速查", tools, itemOrd[0]++);
        saveItem(standardId, "禁止", bans, itemOrd[0]++);
        saveItem(standardId, "索引项(格式)", sample, itemOrd[0]++);
        return standardOrder + 1;
    }

    private void saveItem(Integer codeStandardId, String name, String content, int sortOrder) {
        CodeStandardItem item = new CodeStandardItem();
        item.setName(name);
        item.setContent(content);
        item.setSortOrder(sortOrder);
        item.setCodeStandardId(codeStandardId);
        codeStandardItemRepository.save(item);
    }

    private Integer saveStandard(int order, String name, String content, Integer agentPageConfigId) {
        CodeStandard entity = new CodeStandard();
        entity.setName(name);
        entity.setContent(content);
        entity.setSortOrder(order);
        entity.setAgentPageConfigId(agentPageConfigId);
        return codeStandardRepository.save(entity).getId();
    }

    private Integer saveAgent(int order, String name, String content, boolean linkIndex) {
        AgentPageConfig entity = new AgentPageConfig();
        entity.setName(name);
        entity.setContent(content);
        entity.setSortOrder(order);
        entity.setLinkIndex(linkIndex);
        return agentPageConfigRepository.save(entity).getId();
    }

    private static String joinLines(String... lines) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) {
                sb.append('\n');
            }
            sb.append(lines[i]);
        }
        return sb.toString();
    }
}
