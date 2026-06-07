package com.trosmart.backend.service;

import com.trosmart.backend.entity.MonthlyBill;
import com.trosmart.backend.entity.Record;
import com.trosmart.backend.entity.Room;
import com.trosmart.backend.dto.response.BillResponse;
import com.trosmart.backend.repository.MonthlyBillRepository;
import com.trosmart.backend.repository.RecordRepository;
import com.trosmart.backend.repository.RoomRepository;
import com.trosmart.backend.repository.ContractRepository;
import com.trosmart.backend.repository.UserRepository;
import com.trosmart.backend.util.FileStorageUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class BillService {

    private final RecordRepository recordRepository;
    private final MonthlyBillRepository monthlyBillRepository;
    private final RoomRepository roomRepository;
    private final ContractRepository contractRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final FileStorageUtil fileStorageUtil;

    @Transactional
    public MonthlyBill generateBillFromRecord(Long roomId, Integer month, Integer year,
                                              BigDecimal elecCurrent, BigDecimal waterCurrent,
                                              BigDecimal elecPrevious, BigDecimal waterPrevious,
                                              BigDecimal elecTotalCost) {
        // 1. Tìm hoặc tự động khởi tạo bản ghi số điện nước
        java.util.Optional<Record> recordOpt = recordRepository.findByRoomIdAndBillingMonthAndBillingYear(roomId, month, year);
        Record record;
        if (recordOpt.isPresent()) {
            record = recordOpt.get();
        } else {
            // Kiểm tra hợp đồng đang hoạt động cho phòng
            java.util.List<com.trosmart.backend.entity.Contract> contracts = contractRepository.findByRoomIdAndStatus(roomId, "active");
            com.trosmart.backend.entity.Contract contract = contracts.stream().findFirst()
                    .orElseThrow(() -> new RuntimeException("Phòng này hiện tại không có hợp đồng thuê hoạt động nào! Không thể tạo hóa đơn."));

            // Tìm thông tin phòng để lấy đơn giá
            com.trosmart.backend.entity.Room room = roomRepository.findById(roomId)
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy thông tin phòng!"));

            BigDecimal finalElecPrev = elecPrevious;
            BigDecimal finalWaterPrev = waterPrevious;

            // Nếu chỉ số trước không truyền vào, tìm chỉ số tháng trước đó
            if (finalElecPrev == null || finalWaterPrev == null) {
                int prevMonth = month - 1;
                int prevYear = year;
                if (prevMonth == 0) {
                    prevMonth = 12;
                    prevYear = year - 1;
                }
                java.util.Optional<Record> prevRecordOpt = recordRepository.findByRoomIdAndBillingMonthAndBillingYear(roomId, prevMonth, prevYear);
                if (prevRecordOpt.isPresent()) {
                    if (finalElecPrev == null) finalElecPrev = prevRecordOpt.get().getElecCurrent();
                    if (finalWaterPrev == null) finalWaterPrev = prevRecordOpt.get().getWaterCurrent();
                } else {
                    if (finalElecPrev == null) finalElecPrev = BigDecimal.ZERO;
                    if (finalWaterPrev == null) finalWaterPrev = BigDecimal.ZERO;
                }
            }

            BigDecimal finalElecCur = elecCurrent != null ? elecCurrent : finalElecPrev;
            BigDecimal finalWaterCur = waterCurrent != null ? waterCurrent : finalWaterPrev;

            // Lấy giá trị cấu hình điện nước và tiền thuê của phòng
            BigDecimal basePrice = room.getBasePrice();
            if (basePrice == null && room.getProperty() != null) {
                basePrice = room.getProperty().getBasePrice();
            }
            BigDecimal elecPrice = room.getElecPriceKwh() != null ? room.getElecPriceKwh() : BigDecimal.ZERO;
            BigDecimal waterPrice = room.getWaterPriceM3();
            if (waterPrice == null && room.getProperty() != null) {
                waterPrice = room.getProperty().getWaterPriceM3();
            }
            if (waterPrice == null) waterPrice = BigDecimal.ZERO;
            if (basePrice == null) basePrice = BigDecimal.ZERO;

            record = Record.builder()
                    .roomId(roomId)
                    .contractId(contract.getContractId())
                    .billingMonth(month)
                    .billingYear(year)
                    .elecPrevious(finalElecPrev)
                    .elecCurrent(finalElecCur)
                    .elecAmount(elecPrice)
                    .waterPrevious(finalWaterPrev)
                    .waterCurrent(finalWaterCur)
                    .waterAmount(waterPrice)
                    .appliedNormalPrice(basePrice)
                    .build();

            record = recordRepository.save(record);
        }

        // Kiểm tra xem hóa đơn tháng này của Record đã được tạo trước đó chưa (bỏ qua hóa đơn đã hủy)
        java.util.List<MonthlyBill> existingBills = monthlyBillRepository.findByRecordId(record.getRecordId());
        java.util.Optional<MonthlyBill> activeBillOpt = existingBills.stream()
                .filter(b -> !"cancelled".equalsIgnoreCase(b.getStatus()))
                .findFirst();
        if (activeBillOpt.isPresent()) {
            return activeBillOpt.get();
        }

        // 2. TÍNH LƯỢNG TIÊU THỤ
        BigDecimal elecUsage = BigDecimal.ZERO;
        if (elecTotalCost == null) {
            elecUsage = record.getElecCurrent().subtract(record.getElecPrevious());
            if (elecUsage.compareTo(BigDecimal.ZERO) < 0) {
                throw new RuntimeException("Chỉ số điện mới không được nhỏ hơn chỉ số điện cũ!");
            }
        }
        
        BigDecimal waterUsage = record.getWaterCurrent().subtract(record.getWaterPrevious());
        if (waterUsage.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("Chỉ số nước mới không được nhỏ hơn chỉ số nước cũ!");
        }

        // 3. LOGIC TÍNH TIỀN ĐIỆN (Đã sửa lỗi gán nhầm appliedNormalPrice)
        BigDecimal elecBill = elecTotalCost != null ? elecTotalCost : record.getElecAmount().multiply(elecUsage);

        // 4. LOGIC TÍNH TIỀN NƯỚC
        BigDecimal waterBill = record.getWaterAmount().multiply(waterUsage);

        // 5. Chi phí cố định khác
        BigDecimal aminityBill = BigDecimal.ZERO;
        com.trosmart.backend.entity.Room room = roomRepository.findById(roomId).orElse(null);
        if (room != null && room.getRoomAmenities() != null) {
            aminityBill = room.getRoomAmenities().stream()
                    .map(ra -> ra.getMonthlyFee() != null ? ra.getMonthlyFee() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        // Room monthly rent: use applied_normal_price from the Record
        BigDecimal roomBill = record.getAppliedNormalPrice() != null ? record.getAppliedNormalPrice() : BigDecimal.ZERO;

        // 6. KIỂM TRA HÓA ĐƠN THÁNG ĐẦU TIÊN — cộng thêm tiền cọc nếu có
        // Lấy hợp đồng để kiểm tra startDate
        com.trosmart.backend.entity.Contract contract = contractRepository.findById(record.getContractId())
                .orElse(null);

        BigDecimal depositAmount = BigDecimal.ZERO;
        if (contract != null && contract.getDepositAmount() != null
                && contract.getDepositAmount().compareTo(BigDecimal.ZERO) > 0) {
            java.time.LocalDate startDate = contract.getStartDate();
            // Là tháng đầu tiên nếu month/year của hóa đơn trùng với tháng/năm bắt đầu hợp đồng
            boolean isFirstMonth = (startDate.getMonthValue() == record.getBillingMonth()
                    && startDate.getYear() == record.getBillingYear());
            if (isFirstMonth) {
                depositAmount = contract.getDepositAmount();
            }
        }

        // Tổng tiền hóa đơn tháng (bao gồm cọc nếu tháng đầu)
        BigDecimal totalAmount = roomBill.add(elecBill).add(waterBill).add(aminityBill).add(depositAmount);

        // 7. Build Entity - Đảm bảo truyền đủ các trường Amount tiêu thụ xuống DB
        MonthlyBill bill = MonthlyBill.builder()
                .recordId(record.getRecordId())
                .billingDate(LocalDate.now())
                .roomBill(roomBill)
                .elecBill(elecBill)
                .waterBill(waterBill)
                .amenityBill(aminityBill)
                .depositAmount(depositAmount.compareTo(BigDecimal.ZERO) > 0 ? depositAmount : null)
                .totalAmount(totalAmount)
                .status("unpaid")
                .build();

        MonthlyBill savedBill = monthlyBillRepository.save(bill);

        // Gửi thông báo đến khách thuê
        if (contract != null && contract.getTenantId() != null) {
            try {
                com.trosmart.backend.entity.User tenant = userRepository.findById(contract.getTenantId()).orElse(null);
                if (tenant != null) {
                    notificationService.pushBillDue(
                            tenant,
                            savedBill.getBillId(),
                            savedBill.getTotalAmount().setScale(0, java.math.RoundingMode.HALF_UP).toString()
                    );
                }
            } catch (Exception e) {
                System.err.println("Gửi thông báo hóa đơn thất bại: " + e.getMessage());
            }
        }

        return savedBill;
    }

    public Record getLatestRecord(Long roomId) {
        return recordRepository.findFirstByRoomIdOrderByBillingYearDescBillingMonthDesc(roomId)
                .orElse(null);
    }

    public java.util.List<BillResponse> getBillsByTenantId(Long tenantId) {
        java.util.List<MonthlyBill> bills = monthlyBillRepository.findByTenantId(tenantId);
        return mapToBillResponses(bills);
    }

    public java.util.List<BillResponse> getBillsByRoomId(Long roomId) {
        java.util.List<MonthlyBill> bills = monthlyBillRepository.findByRoomId(roomId);
        java.util.List<MonthlyBill> activeBills = bills.stream()
                .filter(b -> !"cancelled".equalsIgnoreCase(b.getStatus()))
                .collect(java.util.stream.Collectors.toList());
        return mapToBillResponses(activeBills);
    }

    @Transactional
    public MonthlyBill updateBillStatus(Long billId, String status, String paymentProofUrl) {
        MonthlyBill bill = monthlyBillRepository.findById(billId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy hóa đơn!"));
        // Map pending_approval (frontend) to pending_confirm (DB) if needed
        String dbStatus = status;
        if ("pending_approval".equalsIgnoreCase(status)) {
            dbStatus = "pending_confirm";
        }
        bill.setStatus(dbStatus);
        if (paymentProofUrl != null) {
            bill.setPaymentProofUrl(paymentProofUrl);
        }
        if ("paid".equalsIgnoreCase(dbStatus)) {
            bill.setPaidAt(java.time.LocalDateTime.now());
        } else if ("unpaid".equalsIgnoreCase(dbStatus)) {
            bill.setPaymentProofUrl(null);
            bill.setPaidAt(null);
        }
        MonthlyBill savedBill = monthlyBillRepository.save(bill);

        // Gửi thông báo đến chủ nhà khi nhận được bằng chứng thanh toán
        if ("pending_confirm".equalsIgnoreCase(dbStatus)) {
            try {
                Record record = recordRepository.findById(savedBill.getRecordId()).orElse(null);
                if (record != null) {
                    com.trosmart.backend.entity.Contract contract = contractRepository.findById(record.getContractId()).orElse(null);
                    if (contract != null) {
                        com.trosmart.backend.entity.User owner = userRepository.findById(contract.getOwnerId()).orElse(null);
                        com.trosmart.backend.entity.User tenant = userRepository.findById(contract.getTenantId()).orElse(null);
                        if (owner != null && tenant != null) {
                            notificationService.pushPaymentReceived(owner, tenant.getFullName(), savedBill.getBillId());
                        }
                    }
                }
            } catch (Exception e) {
                System.err.println("Gửi thông báo minh chứng thanh toán thất bại: " + e.getMessage());
            }
        }
        return savedBill;
    }

    private java.util.List<BillResponse> mapToBillResponses(java.util.List<MonthlyBill> bills) {
        java.util.List<BillResponse> responses = new java.util.ArrayList<>();
        for (MonthlyBill bill : bills) {
            java.util.Optional<Record> recordOpt = recordRepository.findById(bill.getRecordId());
            if (recordOpt.isPresent()) {
                Record record = recordOpt.get();
                String roomNum = "";
                BigDecimal elecPriceKwh = null;
                BigDecimal waterPriceM3 = null;
                String elecKind = null;
                java.util.Optional<Room> roomOpt = roomRepository.findById(record.getRoomId());
                if (roomOpt.isPresent()) {
                    roomNum = roomOpt.get().getRoomNumber();
                    elecPriceKwh = roomOpt.get().getElecPriceKwh();
                    waterPriceM3 = roomOpt.get().getWaterPriceM3();
                    if (roomOpt.get().getElecKind() != null) {
                        elecKind = roomOpt.get().getElecKind().name();
                    }
                }

                Long ownerId = null;
                Long tenantId = null;
                java.util.Optional<com.trosmart.backend.entity.Contract> contractOpt = contractRepository.findById(record.getContractId());
                if (contractOpt.isPresent()) {
                    ownerId = contractOpt.get().getOwnerId();
                    tenantId = contractOpt.get().getTenantId();
                }

                responses.add(BillResponse.builder()
                        .billId(bill.getBillId())
                        .recordId(bill.getRecordId())
                        .billingDate(bill.getBillingDate())
                        .roomBill(bill.getRoomBill())
                        .elecBill(bill.getElecBill())
                        .waterBill(bill.getWaterBill())
                        .amenityBill(bill.getAmenityBill())
                        .depositAmount(bill.getDepositAmount())
                        .totalAmount(bill.getTotalAmount())
                        .paymentProofUrl(bill.getPaymentProofUrl())
                        .status(bill.getStatus())
                        .paidAt(bill.getPaidAt())
                        .createdAt(bill.getCreatedAt())
                        .billingMonth(record.getBillingMonth())
                        .billingYear(record.getBillingYear())
                        .elecPrevious(record.getElecPrevious())
                        .elecCurrent(record.getElecCurrent())
                        .waterPrevious(record.getWaterPrevious())
                        .waterCurrent(record.getWaterCurrent())
                        .elecAmount(record.getElecAmount())
                        .waterAmount(record.getWaterAmount())
                        .elecPriceKwh(elecPriceKwh)
                        .waterPriceM3(waterPriceM3)
                        .roomNumber(roomNum)
                        .roomId(record.getRoomId())
                        .ownerId(ownerId)
                        .tenantId(tenantId)
                        .elecKind(elecKind)
                        .build());
            }
        }
        return responses;
    }

    public BillResponse getBillById(Long id) {
        java.util.Optional<MonthlyBill> billOpt = monthlyBillRepository.findById(id);
        if (billOpt.isEmpty()) {
            return null;
        }
        MonthlyBill bill = billOpt.get();
        
        java.util.List<MonthlyBill> list = new java.util.ArrayList<>();
        list.add(bill);
        java.util.List<BillResponse> responses = mapToBillResponses(list);
        if (responses.isEmpty()) {
            return null;
        }
        return responses.get(0);
    }

    public java.util.Optional<MonthlyBill> findExistingBill(Long roomId, Integer month, Integer year) {
        return recordRepository.findByRoomIdAndBillingMonthAndBillingYear(roomId, month, year)
                .flatMap(record -> monthlyBillRepository.findByRecordId(record.getRecordId()).stream()
                        .filter(b -> !"cancelled".equalsIgnoreCase(b.getStatus()))
                        .findFirst());
    }

    @Transactional
    public String uploadProof(MultipartFile file) throws java.io.IOException {
        return fileStorageUtil.store(file, "proofs");
    }

    @Transactional
    public void deleteBill(Long billId) {
        MonthlyBill bill = monthlyBillRepository.findById(billId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy hóa đơn!"));
        if ("paid".equalsIgnoreCase(bill.getStatus())) {
            throw new RuntimeException("Không thể xóa hóa đơn đã thanh toán thành công!");
        }
        Long recordId = bill.getRecordId();
        monthlyBillRepository.delete(bill);
        
        // Delete corresponding record so it can be re-generated
        if (recordId != null) {
            recordRepository.deleteById(recordId);
        }
    }

    @Transactional
    public MonthlyBill editBill(Long oldBillId, BigDecimal elecCurrent, BigDecimal waterCurrent,
                                BigDecimal elecPrevious, BigDecimal waterPrevious) {
        MonthlyBill oldBill = monthlyBillRepository.findById(oldBillId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy hóa đơn cũ!"));
        if ("paid".equalsIgnoreCase(oldBill.getStatus())) {
            throw new RuntimeException("Không thể chỉnh sửa hóa đơn đã thanh toán thành công!");
        }

        // 1. Chuyển trạng thái hóa đơn cũ thành "cancelled" (Đã hủy)
        oldBill.setStatus("cancelled");
        monthlyBillRepository.save(oldBill);

        // 2. Tìm bản ghi số điện nước tương ứng
        Record record = recordRepository.findById(oldBill.getRecordId())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy bản ghi số điện nước!"));

        // Cập nhật chỉ số mới nếu được cung cấp
        if (elecCurrent != null) record.setElecCurrent(elecCurrent);
        if (waterCurrent != null) record.setWaterCurrent(waterCurrent);
        if (elecPrevious != null) record.setElecPrevious(elecPrevious);
        if (waterPrevious != null) record.setWaterPrevious(waterPrevious);

        record = recordRepository.save(record);

        // 3. Tính toán lượng tiêu thụ mới
        BigDecimal elecUsage = record.getElecCurrent().subtract(record.getElecPrevious());
        BigDecimal waterUsage = record.getWaterCurrent().subtract(record.getWaterPrevious());

        if (elecUsage.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("Chỉ số điện mới không được nhỏ hơn chỉ số điện cũ!");
        }
        if (waterUsage.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("Chỉ số nước mới không được nhỏ hơn chỉ số nước cũ!");
        }

        // 4. Tính toán tiền điện/nước
        BigDecimal elecBill = record.getElecAmount().multiply(elecUsage);
        BigDecimal waterBill = record.getWaterAmount().multiply(waterUsage);
        BigDecimal amenityBill = BigDecimal.ZERO;
        com.trosmart.backend.entity.Room room = roomRepository.findById(record.getRoomId()).orElse(null);
        if (room != null && room.getRoomAmenities() != null) {
            amenityBill = room.getRoomAmenities().stream()
                    .map(ra -> ra.getMonthlyFee() != null ? ra.getMonthlyFee() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        BigDecimal roomBill = record.getAppliedNormalPrice() != null ? record.getAppliedNormalPrice() : BigDecimal.ZERO;
        BigDecimal totalAmount = roomBill.add(elecBill).add(waterBill).add(amenityBill);

        // 5. Tạo hóa đơn mới
        MonthlyBill newBill = MonthlyBill.builder()
                .recordId(record.getRecordId())
                .billingDate(LocalDate.now())
                .roomBill(roomBill)
                .elecBill(elecBill)
                .waterBill(waterBill)
                .amenityBill(amenityBill)
                .totalAmount(totalAmount)
                .status("unpaid")
                .build();

        MonthlyBill savedBill = monthlyBillRepository.save(newBill);

        // Gửi thông báo đến khách thuê khi chỉnh sửa/tạo hóa đơn mới
        com.trosmart.backend.entity.Contract contract = contractRepository.findById(record.getContractId()).orElse(null);
        if (contract != null && contract.getTenantId() != null) {
            try {
                com.trosmart.backend.entity.User tenant = userRepository.findById(contract.getTenantId()).orElse(null);
                if (tenant != null) {
                    notificationService.pushBillDue(
                            tenant,
                            savedBill.getBillId(),
                            savedBill.getTotalAmount().setScale(0, java.math.RoundingMode.HALF_UP).toString()
                    );
                }
            } catch (Exception e) {
                System.err.println("Gửi thông báo hóa đơn chỉnh sửa thất bại: " + e.getMessage());
            }
        }

        return savedBill;
    }
}

