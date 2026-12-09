package com.project.fashionstore.services;

import com.project.fashionstore.entity.SizeProduct;

import java.util.List;

public interface SizeService {


//    List<Sizes> getsizelist(Long productId) throws Exception;


    List<SizeProduct> getsizelist(Long productId) throws Exception;



}
