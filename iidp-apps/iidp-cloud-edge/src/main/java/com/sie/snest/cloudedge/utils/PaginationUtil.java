package com.sie.snest.cloudedge.utils;

import lombok.Data;


@Data
public class PaginationUtil {

    /**
     * 计算总页数
     * @param pageSize 页面大小:limit
     * @param allRow 总行数:count
     * @return 总页数
     */
    public static long countTotalPage(long pageSize, long allRow) {
        return allRow % pageSize == 0 ? (allRow / pageSize) : (allRow / pageSize) + 1;
    }

    /**
     * 计算当前页的起始行
     * @param pageSize 页面大小:limit
     * @param currentPage 当前页:page
     * @return  当前页的起始行
     */
    public static long countOffset(long pageSize, long currentPage) {
        return pageSize * (currentPage - 1);
    }


}
