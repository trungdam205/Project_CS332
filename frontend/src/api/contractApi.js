import api from './axiosInstance'

export const contractApi = {
  // Tạo hợp đồng nháp (Owner tạo khi chốt phòng)
  create: (data, ownerId) =>
    api.post('/api/contracts/create', data, { params: { ownerId } }),

  // Ký hợp đồng bằng mã OTP
  sign: (data) => api.post('/api/contracts/sign', data),

  // Lấy hợp đồng active của Tenant
  getActiveForTenant: (tenantId) => api.get(`/api/contracts/tenant/${tenantId}`),

  // Lấy hợp đồng active của Room (kèm thông tin khách thuê)
  getActiveForRoom: (roomId) => api.get(`/api/contracts/room/${roomId}/active`),

  // Lấy danh sách hợp đồng chờ ký của Owner
  getPendingForOwner: (ownerId) => api.get(`/api/contracts/owner/${ownerId}/pending`),

  // Lấy danh sách hợp đồng chờ ký của Tenant
  getPendingForTenant: (tenantId) => api.get(`/api/contracts/tenant/${tenantId}/pending`),

  // Lấy tất cả hợp đồng active của Tenant
  getActiveListForTenant: (tenantId) => api.get(`/api/contracts/tenant/${tenantId}/active`),

  // Xóa hợp đồng nháp
  deleteDraft: (contractId) => api.delete(`/api/contracts/${contractId}`),

  // Sinh lại OTP cho hợp đồng
  regenerateOtp: (contractId) => api.post(`/api/contracts/${contractId}/regenerate-otp`),

  // Kết thúc hợp đồng đang hoạt động
  terminate: (contractId) => api.post(`/api/contracts/${contractId}/terminate`),
}
