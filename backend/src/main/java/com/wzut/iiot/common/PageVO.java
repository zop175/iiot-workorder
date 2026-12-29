package com.wzut.iiot.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;
import java.util.List;
import java.util.function.Function;

/** 服务端分页统一出参 */
@Data
public class PageVO<T> {
    private List<T> list;
    private long total;
    private long pageNum;
    private long pageSize;

    public static <E, V> PageVO<V> of(IPage<E> page, Function<E, V> converter) {
        PageVO<V> vo = new PageVO<>();
        vo.setList(page.getRecords().stream().map(converter).toList());
        vo.setTotal(page.getTotal());
        vo.setPageNum(page.getCurrent());
        vo.setPageSize(page.getSize());
        return vo;
    }
}
