package com.example.demo.repository;



import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.UserEntity.loginEntity;

public interface LoginRepository  extends JpaRepository <loginEntity, Long>{
	
	loginEntity findByEmail(String email);
	
}

