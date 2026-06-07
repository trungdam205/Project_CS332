import { useState, useEffect } from 'react'
import { useLocation } from 'react-router-dom'
import {
  FileSignature,
  Building2,
  Calendar,
  DollarSign,
  User,
  CheckCircle,
  AlertTriangle,
  ArrowRight,
  ShieldCheck,
  Plus,
} from 'lucide-react'
import { useAuth } from '../../context/AuthContext'
import { propertyApi } from '../../api/propertyApi'
import { roomApi } from '../../api/roomApi'
import { contractApi } from '../../api/contractApi'
import LoadingSpinner from '../../components/ui/LoadingSpinner'
import { formatCurrency } from '../../utils/formatCurrency'
import { formatDate } from '../../utils/formatDate'

const emptyForm = {
  roomId: '',
  tenantId: '',
  startDate: '',
  endDate: '',
  depositAmount: '',
  rentPricePerMonth: '',
}

export default function ContractsPage() {
  const { user } = useAuth()
  const location = useLocation()
  const [properties, setProperties] = useState([])
  const [rooms, setRooms] = useState([])
  const [selectedPropertyId, setSelectedPropertyId] = useState('')
  
  // State for form
  const [form, setForm] = useState({ ...emptyForm })
  const [loading, setLoading] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  
  // State for created contract
  const [createdContract, setCreatedContract] = useState(null)

  // Pending contracts list state
  const [pendingContracts, setPendingContracts] = useState([])
  const [loadingPending, setLoadingPending] = useState(false)

  // Đọc thông tin chuyển tiếp từ ChatPage nếu có
  useEffect(() => {
    if (location.state) {
      const { propertyId, tenantId } = location.state
      if (propertyId) {
        setSelectedPropertyId(propertyId.toString())
      }
      if (tenantId) {
        setForm((prev) => ({
          ...prev,
          tenantId: tenantId.toString(),
        }))
      }
      // Xoá router state để khi refresh không giữ thông tin cũ
      window.history.replaceState({}, document.title)
    }
  }, [location.state])

  useEffect(() => {
    fetchProperties()
    fetchPendingContracts()
  }, [])

  const fetchPendingContracts = async () => {
    try {
      setLoadingPending(true)
      const res = await contractApi.getPendingForOwner(user.userId)
      const list = res.data?.data || res.data
      setPendingContracts(Array.isArray(list) ? list : [])
    } catch (err) {
      console.error('Không thể tải danh sách hợp đồng chờ ký:', err)
    } finally {
      setLoadingPending(false)
    }
  }

  const handleDeleteDraft = async (contractId) => {
    if (!window.confirm('Bạn có chắc chắn muốn xóa hợp đồng này không?')) return
    try {
      await contractApi.deleteDraft(contractId)
      alert('Xóa hợp đồng thành công!')
      fetchPendingContracts()
      if (createdContract && (createdContract.contractId === contractId || createdContract.contract_id === contractId)) {
        setCreatedContract(null)
      }
    } catch (err) {
      console.error(err)
      alert(err.response?.data?.message || 'Không thể xóa hợp đồng.')
    }
  }

  const handleRegenerateOtp = async (contractId) => {
    try {
      const res = await contractApi.regenerateOtp(contractId)
      const updated = res.data?.data || res.data
      alert('Sinh lại mã OTP mới thành công!')
      fetchPendingContracts()
      if (createdContract && (createdContract.contractId === contractId || createdContract.contract_id === contractId)) {
        setCreatedContract(updated)
      }
    } catch (err) {
      console.error(err)
      alert(err.response?.data?.message || 'Không thể sinh lại mã OTP.')
    }
  }

  const fetchProperties = async () => {
    try {
      setLoading(true)
      const res = await propertyApi.getAll(user.userId)
      const rawData = res.data?.data !== undefined ? res.data.data : res.data
      setProperties(Array.isArray(rawData) ? rawData : [])
    } catch (err) {
      console.error(err)
      setError('Không thể tải danh sách khu trọ.')
    } finally {
      setLoading(false)
    }
  }

  // Tải danh sách phòng khi khu trọ thay đổi
  useEffect(() => {
    if (selectedPropertyId) {
      const targetRoomId = location.state?.roomId
      fetchRoomsOfProperty(selectedPropertyId, targetRoomId)
    } else {
      setRooms([])
    }
  }, [selectedPropertyId])

  const fetchRoomsOfProperty = async (propertyId, targetRoomId) => {
    try {
      const res = await roomApi.getByProperty(propertyId)
      const rawData = res.data?.data !== undefined ? res.data.data : res.data
      const roomList = Array.isArray(rawData) ? rawData : []
      setRooms(roomList)
      
      if (targetRoomId) {
        const selectedRoom = roomList.find((r) => r.roomId === Number(targetRoomId))
        if (selectedRoom) {
          setForm((prev) => ({
            ...prev,
            roomId: targetRoomId.toString(),
            rentPricePerMonth: selectedRoom.basePrice.toString(),
            depositAmount: '0', // Mặc định tiền cọc là 0
          }))
        }
      }
    } catch (err) {
      console.error(err)
    }
  }

  // Tự động điền giá thuê khi phòng thay đổi
  const handleRoomChange = (e) => {
    const roomId = e.target.value
    const selectedRoom = rooms.find((r) => r.roomId === Number(roomId))
    
    setForm({
      ...form,
      roomId,
      rentPricePerMonth: selectedRoom ? selectedRoom.basePrice.toString() : '',
      depositAmount: '0', // Mặc định tiền cọc là 0
    })
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (!form.roomId || !form.tenantId || !form.startDate || !form.endDate || !form.depositAmount || !form.rentPricePerMonth) {
      setError('Vui lòng điền đầy đủ các thông tin hợp đồng.')
      return
    }

    const start = new Date(form.startDate)
    const end = new Date(form.endDate)
    if (end <= start) {
      setError('Ngày kết thúc hợp đồng phải sau ngày bắt đầu!')
      return
    }

    const selectedRoom = rooms.find((r) => r.roomId === Number(form.roomId))
    if (selectedRoom && selectedRoom.status?.toLowerCase() === 'unavailable') {
      setError('Phòng này đã được cho thuê và ở trạng thái không khả dụng. Không thể tạo hợp đồng mới!')
      return
    }

    try {
      setSubmitting(true)
      setError('')
      const data = {
        roomId: Number(form.roomId),
        tenantId: Number(form.tenantId),
        startDate: form.startDate,
        endDate: form.endDate,
        depositAmount: Number(form.depositAmount),
        rentPricePerMonth: Number(form.rentPricePerMonth),
      }

      // Tạo hợp đồng với ownerId của user đang đăng nhập
      const res = await contractApi.create(data, user.userId)
      const created = res.data?.data || res.data
      setCreatedContract({
        ...created,
        rentPricePerMonth: data.rentPricePerMonth
      })
      setForm({ ...emptyForm })
      setSelectedPropertyId('')
      fetchPendingContracts()
    } catch (err) {
      setError(err.response?.data?.message || 'Không thể tạo hợp đồng. Vui lòng kiểm tra lại thông tin.')
      console.error(err)
    } finally {
      setSubmitting(false)
    }
  }

  const handleCreateNew = () => {
    setCreatedContract(null)
    setError('')
  }

  if (loading) {
    return (
      <div className="flex justify-center items-center py-20">
        <LoadingSpinner size="lg" text="Đang tải dữ liệu khu trọ..." />
      </div>
    )
  }

  return (
    <div className="animate-fade-in max-w-3xl mx-auto">
      {/* Page Header */}
      <div className="mb-6">
        <h1 className="text-2xl font-bold text-surface-900 flex items-center gap-2">
          <FileSignature className="text-primary-600" size={24} />
          Tạo hợp đồng thuê phòng
        </h1>
        <p className="text-sm text-surface-500 mt-1">
          Lập hợp đồng thuê phòng cho người thuê và phát hành mã OTP để ký kết điện tử.
        </p>
      </div>

      {createdContract ? (
        /* SUCCESS STATUS PANEL */
        <div className="bg-white border border-surface-200 rounded-3xl p-8 shadow-xl shadow-surface-100/50 animate-scale-in">
          <div className="flex flex-col items-center text-center mb-6">
            <div className="p-3 bg-accent-50 text-accent-600 rounded-full mb-4 animate-bounce-slow">
              <ShieldCheck size={48} className="stroke-2" />
            </div>
            <h2 className="text-xl font-bold text-surface-950">Tạo hợp đồng thành công!</h2>
            <p className="text-sm text-surface-500 mt-1">Hợp đồng đã được lưu dưới dạng chờ ký.</p>
            <div className="mt-3 flex items-center gap-2">
              <span className="text-xs font-medium text-surface-400">Trạng thái hiện tại:</span>
              <span className="text-xs font-semibold px-2.5 py-0.5 bg-warning-50 text-warning-700 rounded-full uppercase border border-warning-200 animate-pulse">
                Chờ ký
              </span>
            </div>
          </div>

          <div className="bg-surface-50 rounded-2xl p-6 mb-6 space-y-4 border border-surface-100">
            <h3 className="font-semibold text-surface-900 text-sm border-b border-surface-200 pb-2">
              Thông tin hợp đồng #{createdContract.contractId || createdContract.contract_id}
            </h3>
            
            <div className="grid grid-cols-2 gap-4 text-sm">
              <div>
                <span className="text-surface-400">ID Hợp đồng</span>
                <p className="font-semibold text-primary-600 mt-0.5">#{createdContract.contractId || createdContract.contract_id}</p>
              </div>
              <div>
                <span className="text-surface-400">Trạng thái</span>
                <p className={`font-semibold mt-0.5 uppercase ${
                  createdContract.status?.toLowerCase() === 'active' 
                    ? 'text-emerald-600' 
                    : createdContract.status?.toLowerCase() === 'pending'
                    ? 'text-warning-600'
                    : 'text-surface-600'
                }`}>
                  {createdContract.status?.toLowerCase() === 'pending' ? 'Chờ ký' : 
                   createdContract.status?.toLowerCase() === 'active' ? 'Đã ký' : 
                   createdContract.status?.toLowerCase() === 'terminated' ? 'Đã kết thúc' : 
                   createdContract.status?.toLowerCase() === 'expired' ? 'Hết hạn' : 
                   createdContract.status}
                </p>
              </div>
              <div>
                <span className="text-surface-400">ID Người thuê</span>
                <p className="font-semibold text-surface-800 mt-0.5">{createdContract.tenantId || createdContract.tenant_id}</p>
              </div>
              <div>
                <span className="text-surface-400">ID Phòng trọ</span>
                <p className="font-semibold text-surface-800 mt-0.5">{createdContract.roomId || createdContract.room_id}</p>
              </div>
              <div>
                <span className="text-surface-400">Giá thuê / tháng</span>
                <p className="font-semibold text-primary-600 mt-0.5">
                  {formatCurrency(createdContract.rentPricePerMonth || createdContract.rent_price_per_month)}
                </p>
              </div>
              <div>
                <span className="text-surface-400">Tiền đặt cọc</span>
                <p className="font-semibold text-surface-800 mt-0.5">
                  {formatCurrency(createdContract.depositAmount || createdContract.deposit_amount)}
                </p>
              </div>
              <div>
                <span className="text-surface-400">Ngày bắt đầu</span>
                <p className="font-semibold text-surface-800 mt-0.5">
                  {formatDate(createdContract.startDate || createdContract.start_date)}
                </p>
              </div>
              <div>
                <span className="text-surface-400">Ngày kết thúc</span>
                <p className="font-semibold text-surface-800 mt-0.5">
                  {formatDate(createdContract.endDate || createdContract.end_date)}
                </p>
              </div>
            </div>

            {/* OTP Section */}
            {(createdContract.eSignatureOtp || createdContract.esignatureOtp || createdContract.esignature_otp) && (
              <div className="mt-6 p-4 bg-primary-50 rounded-xl border border-primary-100 flex flex-col items-center">
                <span className="text-xs font-semibold text-primary-700 tracking-wider">MÃ KÝ HỢP ĐỒNG (OTP)</span>
                <span className="text-3xl font-extrabold text-primary-600 tracking-widest mt-1.5">
                  {createdContract.eSignatureOtp || createdContract.esignatureOtp || createdContract.esignature_otp}
                </span>
                <p className="text-xs text-primary-600 mt-2 text-center max-w-xs leading-relaxed">
                  Cung cấp mã số hợp đồng <strong>#{createdContract.contractId || createdContract.contract_id}</strong> và mã OTP này cho người thuê để họ thực hiện ký điện tử trên tài khoản của họ.
                </p>
              </div>
            )}
          </div>

          <div className="flex justify-center">
            <button
              onClick={handleCreateNew}
              className="flex items-center gap-2 px-5 py-2.5 bg-primary-600 text-white font-medium rounded-xl hover:bg-primary-700 transition-colors"
            >
              <Plus size={18} />
              Tạo hợp đồng tiếp theo
            </button>
          </div>
        </div>
      ) : (
        /* CREATE FORM */
        <div className="bg-white border border-surface-200 rounded-3xl p-6 sm:p-8 shadow-xl shadow-surface-100/50">
          <form onSubmit={handleSubmit} className="space-y-6">
            {error && (
              <div className="p-4 bg-danger-50 text-danger-600 text-sm rounded-xl flex items-start gap-2.5">
                <AlertTriangle size={18} className="shrink-0 mt-0.5" />
                <span>{error}</span>
              </div>
            )}

            {/* Property and Room Selection */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
              <div>
                <label className="block text-sm font-medium text-surface-700 mb-1.5 flex items-center gap-1.5">
                  <Building2 size={16} className="text-surface-400" />
                  Chọn khu trọ
                </label>
                <select
                  value={selectedPropertyId}
                  onChange={(e) => setSelectedPropertyId(e.target.value)}
                  className="w-full px-4 py-2.5 bg-white border border-surface-200 rounded-xl focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 outline-none text-sm transition-all"
                  required
                >
                  <option value="">-- Chọn khu trọ --</option>
                  {properties.map((p) => (
                    <option key={p.propertyId} value={p.propertyId}>
                      {p.name}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-sm font-medium text-surface-700 mb-1.5 flex items-center gap-1.5">
                  <Building2 size={16} className="text-surface-400" />
                  Chọn phòng trọ
                </label>
                <select
                  value={form.roomId}
                  onChange={handleRoomChange}
                  className="w-full px-4 py-2.5 bg-white border border-surface-200 rounded-xl focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 outline-none text-sm transition-all"
                  disabled={!selectedPropertyId}
                  required
                >
                  <option value="">-- Chọn phòng --</option>
                  {rooms.map((r) => {
                    const isRented = r.status?.toLowerCase() === 'unavailable'
                    return (
                      <option 
                        key={r.roomId} 
                        value={r.roomId}
                        disabled={isRented}
                        className={isRented ? 'text-surface-400 bg-surface-50 cursor-not-allowed' : ''}
                      >
                        Phòng {r.roomNumber} - {formatCurrency(r.basePrice)} {isRented ? '(Đã cho thuê)' : '(Trống)'}
                      </option>
                    )
                  })}
                </select>
              </div>
            </div>

            {/* Tenant ID and Monthly Price */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
              <div>
                <label className="block text-sm font-medium text-surface-700 mb-1.5 flex items-center gap-1.5">
                  <User size={16} className="text-surface-400" />
                  ID Khách thuê (Tenant ID)
                </label>
                <input
                  type="number"
                  required
                  placeholder="Nhập ID tài khoản khách thuê"
                  value={form.tenantId}
                  onChange={(e) => setForm({ ...form, tenantId: e.target.value })}
                  className="w-full px-4 py-2.5 bg-white border border-surface-200 rounded-xl focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 outline-none text-sm transition-all"
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-surface-700 mb-1.5 flex items-center gap-1.5">
                  <DollarSign size={16} className="text-surface-400" />
                  Giá thuê hàng tháng (VND)
                </label>
                <input
                  type="number"
                  required
                  placeholder="Giá phòng hàng tháng"
                  value={form.rentPricePerMonth}
                  onChange={(e) => setForm({ ...form, rentPricePerMonth: e.target.value })}
                  className="w-full px-4 py-2.5 bg-white border border-surface-200 rounded-xl focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 outline-none text-sm transition-all"
                />
              </div>
            </div>

            {/* Deposit and Date bounds */}
            <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
              <div>
                <label className="block text-sm font-medium text-surface-700 mb-1.5 flex items-center gap-1.5">
                  <DollarSign size={16} className="text-surface-400" />
                  Tiền đặt cọc (VND)
                </label>
                <input
                  type="number"
                  required
                  placeholder="Tiền cọc giữ phòng"
                  value={form.depositAmount}
                  onChange={(e) => setForm({ ...form, depositAmount: e.target.value })}
                  className="w-full px-4 py-2.5 bg-white border border-surface-200 rounded-xl focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 outline-none text-sm transition-all"
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-surface-700 mb-1.5 flex items-center gap-1.5">
                  <Calendar size={16} className="text-surface-400" />
                  Ngày bắt đầu
                </label>
                <input
                  type="date"
                  required
                  value={form.startDate}
                  onChange={(e) => {
                    const newStart = e.target.value
                    setForm((prev) => {
                      const updated = { ...prev, startDate: newStart }
                      if (prev.endDate && prev.endDate < newStart) {
                        updated.endDate = ''
                      }
                      return updated
                    })
                  }}
                  className="w-full px-4 py-2.5 bg-white border border-surface-200 rounded-xl focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 outline-none text-sm transition-all"
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-surface-700 mb-1.5 flex items-center gap-1.5">
                  <Calendar size={16} className="text-surface-400" />
                  Ngày kết thúc
                </label>
                <input
                  type="date"
                  required
                  value={form.endDate}
                  min={form.startDate}
                  onChange={(e) => setForm({ ...form, endDate: e.target.value })}
                  className="w-full px-4 py-2.5 bg-white border border-surface-200 rounded-xl focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 outline-none text-sm transition-all"
                />
              </div>
            </div>

            {/* Info Hint */}
            <div className="bg-surface-50 border border-surface-200 p-4 rounded-2xl flex items-start gap-3">
              <CheckCircle className="text-accent-500 shrink-0 mt-0.5 animate-pulse-soft" size={18} />
              <p className="text-xs text-surface-600 leading-relaxed">
                Sau khi tạo hợp đồng, hệ thống sẽ phát sinh mã OTP ký hợp đồng. Khách thuê (Tenant) có thể ký điện tử bằng cách nhập mã này trong tài khoản của họ. Hợp đồng sẽ chuyển sang trạng thái hoạt động ngay khi ký.
              </p>
            </div>

            <div className="flex justify-end pt-4 border-t border-surface-150">
              <button
                type="submit"
                disabled={submitting}
                className="w-full sm:w-auto flex items-center justify-center gap-2 px-6 py-3 bg-primary-600 hover:bg-primary-700 disabled:opacity-60 text-white font-semibold rounded-xl transition-all shadow-lg shadow-primary-500/10"
              >
                {submitting ? 'Đang tạo hợp đồng...' : 'Tạo hợp đồng'}
                <ArrowRight size={18} />
              </button>
            </div>
          </form>
        </div>
      )}

      {/* PENDING CONTRACTS LIST SECTION */}
      <div className="mt-8 bg-white border border-surface-200 rounded-3xl p-6 sm:p-8 shadow-xl shadow-surface-100/50">
        <h2 className="text-lg font-bold text-surface-900 mb-6 flex items-center gap-2">
          <Calendar className="text-primary-600" size={20} />
          Danh sách hợp đồng đang chờ ký
        </h2>

        {loadingPending ? (
          <div className="text-center py-6 text-sm text-surface-400">Đang tải danh sách...</div>
        ) : pendingContracts.length === 0 ? (
          <div className="text-center py-8 text-sm text-surface-400 bg-surface-50 rounded-2xl border border-dashed border-surface-200">
            Chưa có hợp đồng nào đang chờ khách thuê ký.
          </div>
        ) : (
          <div className="space-y-4">
            {pendingContracts.map((c) => (
              <div key={c.contractId || c.contract_id} className="border border-surface-200 rounded-2xl p-5 hover:bg-surface-50/35 transition-colors">
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                  <div className="space-y-2">
                    <div className="flex items-center gap-2.5">
                      <span className="font-bold text-surface-900 text-sm">Hợp đồng #HD{c.contractId || c.contract_id}</span>
                      <span className="px-2.5 py-0.5 bg-warning-50 text-warning-700 rounded-full text-[10px] font-semibold uppercase border border-warning-200">
                        Chờ ký
                      </span>
                    </div>
                    <div className="grid grid-cols-2 gap-x-6 gap-y-1 text-xs text-surface-500">
                      <p>Phòng: <span className="font-semibold text-surface-850">ID {c.roomId || c.room_id}</span></p>
                      <p>Khách thuê: <span className="font-semibold text-surface-850">ID {c.tenantId || c.tenant_id}</span></p>
                      <p>Đặt cọc: <span className="font-semibold text-primary-600">{formatCurrency(c.depositAmount || c.deposit_amount)}</span></p>
                      <p>Giá phòng: <span className="font-semibold text-surface-800">{formatCurrency(c.rentPricePerMonth || c.rent_price_per_month)}</span></p>
                      <p>Ngày bắt đầu: <span className="font-medium text-surface-800">{formatDate(c.startDate || c.start_date)}</span></p>
                      <p>Ngày kết thúc: <span className="font-medium text-surface-800">{formatDate(c.endDate || c.end_date)}</span></p>
                    </div>
                  </div>
                  <div className="flex flex-col items-stretch sm:items-end gap-3.5 shrink-0">
                    <div className="p-2.5 bg-primary-50 rounded-xl border border-primary-100 flex flex-col items-center sm:items-end">
                      <span className="text-[10px] font-semibold text-primary-700 tracking-wider text-center">MÃ KÝ HỢP ĐỒNG (OTP)</span>
                      <span className="text-xl font-bold text-primary-650 tracking-wider mt-0.5">
                        {c.eSignatureOtp || c.esignatureOtp || c.esignature_otp}
                      </span>
                    </div>
                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => handleRegenerateOtp(c.contractId || c.contract_id)}
                        className="px-3 py-1.5 bg-slate-100 hover:bg-slate-200 text-slate-700 text-xs font-semibold rounded-lg transition-colors cursor-pointer"
                      >
                        Sinh lại OTP
                      </button>
                      <button
                        type="button"
                        onClick={() => handleDeleteDraft(c.contractId || c.contract_id)}
                        className="px-3 py-1.5 bg-danger-50 hover:bg-danger-100 text-danger-600 text-xs font-semibold rounded-lg transition-colors cursor-pointer"
                      >
                        Xóa hợp đồng
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  )
}
