package com.trosmart.backend.repository;

import com.trosmart.backend.model.MonthlyBill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MonthlyBillRepository extends JpaRepository<MonthlyBill, Long> {
    List<MonthlyBill> findByContractId(Long contractId);
    List<MonthlyBill> findByStatus(String status); // Phục vụ hiển thị phòng nợ tiền trên Dashboard (UR-L056)
}