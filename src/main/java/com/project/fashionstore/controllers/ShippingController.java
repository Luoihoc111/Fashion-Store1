package com.project.fashionstore.controllers;
import com.project.fashionstore.dtos.OrderDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("${api.prefix}/Shipping")
@RequiredArgsConstructor
public class ShippingController {


    // Endpoint khung cho tinh nang giao hang (hien chua trien khai logic)
    @PostMapping("")
    public ResponseEntity<?> Shipping(
            @RequestHeader("Token") String token,
            @RequestBody OrderDTO order
    ){
        try{



            return null;
        }catch (Exception e){


            return null;
        }

    }





}
