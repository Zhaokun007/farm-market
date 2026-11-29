package com.example.farm.common;

import lombok.Data;

import java.util.List;

@Data
public class PageResult<T> {
    private Long total;
    private List<T> records;

    /** 无参构造：供框架反序列化或手动 set 使用。 */
    public PageResult() {}

    /** 分页结果构造：总条数 + 当前页记录。 */
    public PageResult(Long total, List<T> records) {
        this.total = total;
        this.records = records;
    }
}
