package com.example.demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.demo.UserEntity.SubscriptionEntity;

public interface SubscriptionRepository
        extends JpaRepository<SubscriptionEntity, Long> {

}