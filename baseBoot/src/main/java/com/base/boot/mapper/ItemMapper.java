package com.base.boot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.base.boot.entity.Item;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ItemMapper extends BaseMapper<Item> {

    @Update("UPDATE biz_item SET view_count = view_count + 1 WHERE id = #{id} AND deleted = 0")
    int incrementViewCount(@Param("id") Long id);

    /** 下单原子扣减库存：当库存扣至 0 时自动将状态置为 2(交易中)，防并发超卖。 */
    @Update("""
            UPDATE biz_item
            SET stock = stock - 1,
                status = CASE WHEN stock - 1 <= 0 THEN 2 ELSE status END
            WHERE id = #{id} AND deleted = 0 AND status = 1 AND stock >= 1
            """)
    int lockStock(@Param("id") Long id);

    /** 取消订单时恢复库存：若原状态为 2(交易中) 则恢复为 1(上架)。 */
    @Update("""
            UPDATE biz_item
            SET stock = stock + 1,
                status = CASE WHEN status = 2 THEN 1 ELSE status END
            WHERE id = #{id} AND deleted = 0
            """)
    int releaseStock(@Param("id") Long id);

    /** 二手售卖确认收货完结时：若库存已为 0 且处于交易中，则标记为 3(已售出)。 */
    @Update("""
            UPDATE biz_item
            SET status = 3
            WHERE id = #{id} AND deleted = 0 AND stock <= 0 AND status = 2
            """)
    int markSoldOutIfEmpty(@Param("id") Long id);
}
