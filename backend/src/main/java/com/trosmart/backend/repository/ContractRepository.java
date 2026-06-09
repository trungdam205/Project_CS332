package com.trosmart.backend.repository;

import com.trosmart.backend.entity.Contract;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ContractRepository extends JpaRepository<Contract, Long> {
    List<Contract> findByTenantId(Long tenantId);
    List<Contract> findByRoomIdAndStatus(Long roomId, String status);
    List<Contract> findByOwnerIdAndStatus(Long ownerId, String status);
    List<Contract> findByTenantIdAndStatus(Long tenantId, String status);
    List<Contract> findByStatusAndEndDateBetween(String status, LocalDate from, LocalDate to);
}