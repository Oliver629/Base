package com.base.boot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.base.boot.dto.WantedOfferCreateRequest;
import com.base.boot.dto.WantedQuery;
import com.base.boot.dto.WantedSaveRequest;
import com.base.boot.entity.Wanted;
import com.base.boot.vo.WantedOfferVO;
import com.base.boot.vo.WantedVO;

import java.util.List;

public interface WantedService extends IService<Wanted> {

    IPage<WantedVO> pagePublic(WantedQuery query, Page<Wanted> page);

    IPage<WantedVO> pageMy(String username, WantedQuery query, Page<Wanted> page);

    IPage<WantedVO> pageAdmin(WantedQuery query, Page<Wanted> page);

    WantedVO getDetail(Long id, String currentUsernameOrNull);

    Long createWanted(String username, WantedSaveRequest request);

    boolean updateWanted(String username, Long id, WantedSaveRequest request);

    boolean updateStatus(String username, Long id, Integer status);

    boolean deleteWanted(String username, Long id);

    List<WantedOfferVO> listOffers(Long wantedId);

    WantedOfferVO createOffer(String username, WantedOfferCreateRequest request);

    boolean deleteOffer(String username, Long offerId);
}
