package com.example.customer_api.dto;

import lombok.Data;

@Data
public class CustomerUpdateDTO {
    
    private String fullName;
    private String email;
    private String phone;
    private String address;
}
