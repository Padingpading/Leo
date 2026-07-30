# 具体索引(数据模型与Mapper)

> DO / Mapper / 必要时 XML

**原则**  
实体后缀 `DO`；Mapper 继承基类；简单条件用 Wrapper，复杂才写 XML。

**工具速查**  
`@TableName` `@TableId` `@Data`；软删 `status`

**禁止**  
实体用 Builder；简单查询硬写 XML

**索引项(格式)**
```java
@TableName("xxx_table")
@Data
public class XxxDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String bizId;
    private Integer status;
    private Date createTime;
}

public interface XxxMapper extends SuperMapper<XxxDO> {
}
```

