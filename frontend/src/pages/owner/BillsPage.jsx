import { useState, useEffect } from 'react'
import { useLocation } from 'react-router-dom'
import {
  Receipt,
  Building2,
  Calendar,
  Zap,
  Droplets,
  Wifi,
  DollarSign,
  AlertTriangle,
  ArrowRight,
  FileText,
  Printer,
  Share2,
  History,
  ChevronRight,
  DoorOpen,
  X,
} from 'lucide-react'
import { useAuth } from '../../context/AuthContext'
import { propertyApi } from '../../api/propertyApi'
import { roomApi } from '../../api/roomApi'
import { billApi } from '../../api/billApi'
import LoadingSpinner from '../../components/ui/LoadingSpinner'
import { formatCurrency } from '../../utils/formatCurrency'

const MONTHS = Array.from({ length: 12 }, (_, i) => i + 1)
const CURRENT_YEAR = new Date().getFullYear()
const YEARS = Array.from({ length: 11 }, (_, i) => CURRENT_YEAR - 5 + i)

export default function BillsPage() {
  const { user } = useAuth()
  const location = useLocation()
  const [properties, setProperties] = useState([])
  const [rooms, setRooms] = useState([])
  const [selectedPropertyId, setSelectedPropertyId] = useState('')

  // Form values
  const [selectedRoomId, setSelectedRoomId] = useState('')
  const [month, setMonth] = useState(new Date().getMonth() + 1)
  const [year, setYear] = useState(CURRENT_YEAR)

  // Meter readings values
  const [elecPrevious, setElecPrevious] = useState('')
  const [elecCurrent, setElecCurrent] = useState('')
  const [waterPrevious, setWaterPrevious] = useState('')
  const [waterCurrent, setWaterCurrent] = useState('')
  const [elecTotalCost, setElecTotalCost] = useState('')
  const [fetchingLatest, setFetchingLatest] = useState(false)

  // Room bills history (for form section)
  const [roomBills, setRoomBills] = useState([])
  const [loadingBills, setLoadingBills] = useState(false)

  // Loading & state
  const [loading, setLoading] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')

  // Generated bill response
  const [generatedBill, setGeneratedBill] = useState(null)

  // === Bill History Section (standalone) ===
  const [historyPropertyId, setHistoryPropertyId] = useState('')
  const [historyRooms, setHistoryRooms] = useState([])
  const [historyLoadingRooms, setHistoryLoadingRooms] = useState(false)
  const [historySelectedRoom, setHistorySelectedRoom] = useState(null)
  const [historyBills, setHistoryBills] = useState([])
  const [historyLoadingBills, setHistoryLoadingBills] = useState(false)

  // === History filter: month/year ===
  const [historyFilterMonth, setHistoryFilterMonth] = useState('')
  const [historyFilterYear, setHistoryFilterYear] = useState('')
  const [historyRoomBillMap, setHistoryRoomBillMap] = useState({})
  const [historyLoadingAll, setHistoryLoadingAll] = useState(false)
  const [historyStatFilter, setHistoryStatFilter] = useState('all') // 'all' | 'pending' | 'paid'


  // === Edit & Delete Bill States ===
  const [editBillObj, setEditBillObj] = useState(null)
  const [editElecPrev, setEditElecPrev] = useState('')
  const [editElecCur, setEditElecCur] = useState('')
  const [editWaterPrev, setEditWaterPrev] = useState('')
  const [editWaterCur, setEditWaterCur] = useState('')
  const [savingEdit, setSavingEdit] = useState(false)

  useEffect(() => {
    fetchProperties()
  }, [])

  // Auto-populate from state if navigated with state
  useEffect(() => {
    if (location.state?.propertyId) {
      setSelectedPropertyId(Number(location.state.propertyId))
      window.history.replaceState({}, document.title)
    }
  }, [location.state])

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

  useEffect(() => {
    if (selectedPropertyId) {
      fetchRoomsOfProperty(selectedPropertyId)
    } else {
      setRooms([])
      setSelectedRoomId('')
    }
  }, [selectedPropertyId])

  const fetchRoomsOfProperty = async (propertyId) => {
    try {
      const res = await roomApi.getByProperty(propertyId)
      const rawData = res.data?.data !== undefined ? res.data.data : res.data
      const roomList = Array.isArray(rawData) ? rawData : []
      setRooms(roomList)

      // Auto-select room ID if present in location state
      if (location.state?.roomId) {
        const hasRoom = roomList.some(r => r.roomId === Number(location.state.roomId))
        if (hasRoom) {
          setSelectedRoomId(Number(location.state.roomId))
        }
      }
    } catch (err) {
      console.error(err)
    }
  }

  useEffect(() => {
    if (selectedRoomId) {
      fetchLatestRecord(selectedRoomId)
      fetchRoomBills(selectedRoomId)
    } else {
      setElecPrevious('')
      setElecCurrent('')
      setWaterPrevious('')
      setWaterCurrent('')
      setElecTotalCost('')
      setRoomBills([])
    }
  }, [selectedRoomId])


  // === History Section Effects & Handlers ===
  useEffect(() => {
    if (historyPropertyId) {
      fetchHistoryRooms(historyPropertyId)
      setHistorySelectedRoom(null)
      setHistoryBills([])
      setHistoryRoomBillMap({})
      setHistoryFilterMonth('')
      setHistoryFilterYear('')
      setHistoryStatFilter('all')
    } else {
      setHistoryRooms([])
      setHistorySelectedRoom(null)
      setHistoryBills([])
      setHistoryRoomBillMap({})
    }
  }, [historyPropertyId])

  const fetchHistoryRooms = async (propertyId) => {
    try {
      setHistoryLoadingRooms(true)
      const res = await roomApi.getByProperty(propertyId)
      const rawData = res.data?.data !== undefined ? res.data.data : res.data
      setHistoryRooms(Array.isArray(rawData) ? rawData : [])
    } catch (err) {
      console.error(err)
    } finally {
      setHistoryLoadingRooms(false)
    }
  }

  const fetchHistoryBills = async (room) => {
    setHistorySelectedRoom(room)
    setHistoryBills([])
    try {
      setHistoryLoadingBills(true)
      const res = await billApi.getBillsForRoom(room.roomId)
      const list = res.data?.data || res.data
      setHistoryBills(Array.isArray(list) ? list : [])
    } catch (err) {
      console.error(err)
    } finally {
      setHistoryLoadingBills(false)
    }
  }

  // Fetch bills for ALL rented rooms filtered by month/year
  const fetchAllRoomBills = async (roomsList, m, y) => {
    const rented = roomsList.filter(r => r.status?.toLowerCase() === 'unavailable')
    if (rented.length === 0) return
    try {
      setHistoryLoadingAll(true)
      const map = {}
      await Promise.all(
        rented.map(async (room) => {
          try {
            const res = await billApi.getBillsForRoom(room.roomId)
            const list = res.data?.data || res.data
            const bills = Array.isArray(list) ? list : []
            const found = bills.find(
              b => Number(b.billingMonth) === Number(m) && Number(b.billingYear) === Number(y)
            )
            map[room.roomId] = found || null
          } catch {
            map[room.roomId] = null
          }
        })
      )
      setHistoryRoomBillMap(map)
    } finally {
      setHistoryLoadingAll(false)
    }
  }

  // Trigger fetch when filter changes
  useEffect(() => {
    if (historyPropertyId && historyFilterMonth && historyFilterYear && historyRooms.length > 0) {
      fetchAllRoomBills(historyRooms, historyFilterMonth, historyFilterYear)
    } else {
      setHistoryRoomBillMap({})
    }
  }, [historyFilterMonth, historyFilterYear, historyRooms])

  const fetchLatestRecord = async (roomId) => {
    try {
      setFetchingLatest(true)
      const res = await billApi.getLatestRecord(roomId)
      const record = res.data?.data || res.data
      if (record) {
        setElecPrevious(record.elecCurrent !== undefined ? record.elecCurrent : 0)
        setWaterPrevious(record.waterCurrent !== undefined ? record.waterCurrent : 0)
      } else {
        setElecPrevious(0)
        setWaterPrevious(0)
      }
    } catch (err) {
      console.error('Error fetching latest record', err)
      setElecPrevious(0)
      setWaterPrevious(0)
    } finally {
      setFetchingLatest(false)
    }
  }

  const fetchRoomBills = async (roomId) => {
    try {
      setLoadingBills(true)
      const res = await billApi.getBillsForRoom(roomId)
      const list = res.data?.data || res.data
      setRoomBills(Array.isArray(list) ? list : [])
    } catch (err) {
      console.error('Error fetching room bills', err)
    } finally {
      setLoadingBills(false)
    }
  }

  const handleConfirmPayment = async (billId) => {
    try {
      if (!window.confirm('Xác nhận khách thuê đã thanh toán hóa đơn này?')) return
      await billApi.updateBillStatus(billId, 'paid')
      alert('Đã xác nhận thanh toán thành công!')
      if (selectedRoomId) {
        fetchRoomBills(selectedRoomId)
      }
    } catch (err) {
      console.error(err)
      alert('Không thể xác nhận thanh toán.')
    }
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (!selectedRoomId || !month || !year) {
      setError('Vui lòng chọn phòng, tháng và năm.')
      return
    }

    const isExists = roomBills.some(
      b => Number(b.billingMonth) === Number(month) &&
           Number(b.billingYear) === Number(year) &&
           b.status?.toLowerCase() !== 'cancelled'
    )
    if (isExists) {
      setError(`Hóa đơn cho Tháng ${month}/Năm ${year} của phòng này đã tồn tại và đang hoạt động!`)
      return
    }

    try {
      setSubmitting(true)
      setError('')
      setGeneratedBill(null)

      const res = await billApi.generateFromRecord(
        Number(selectedRoomId),
        Number(month),
        Number(year),
        elecCurrent !== '' ? Number(elecCurrent) : null,
        waterCurrent !== '' ? Number(waterCurrent) : null,
        elecPrevious !== '' ? Number(elecPrevious) : null,
        waterPrevious !== '' ? Number(waterPrevious) : null,
        elecTotalCost !== '' ? Number(elecTotalCost) : null
      )

      setGeneratedBill(res.data?.data || res.data)
      if (selectedRoomId) {
        fetchRoomBills(Number(selectedRoomId))
      }
    } catch (err) {
      setError(
        err.response?.data?.message ||
        'Không thể tạo hóa đơn. Vui lòng kiểm tra lại thông tin chỉ số điện nước hoặc đảm bảo phòng đã được thuê ký hợp đồng.'
      )
      console.error(err)
    } finally {
      setSubmitting(false)
    }
  }

  const handleReset = () => {
    setGeneratedBill(null)
    setError('')
    setElecCurrent('')
    setWaterCurrent('')
    setElecTotalCost('')
  }

  const handleDeleteBill = async (billId) => {
    if (!window.confirm('Bạn có chắc chắn muốn xóa hóa đơn này không? Mọi thông tin liên quan và số điện nước của tháng này sẽ bị xóa khỏi hệ thống.')) return
    try {
      setLoading(true)
      await billApi.deleteBill(billId)
      alert('Xóa hóa đơn thành công!')
      if (selectedRoomId) {
        fetchRoomBills(selectedRoomId)
      }
      if (historySelectedRoom) {
        fetchHistoryBills(historySelectedRoom)
      }
    } catch (err) {
      console.error(err)
      alert(err.response?.data?.message || 'Không thể xóa hóa đơn.')
    } finally {
      setLoading(false)
    }
  }

  const handleStartEdit = (bill) => {
    setEditBillObj(bill)
    setEditElecPrev(bill.elecPrevious !== undefined ? bill.elecPrevious : 0)
    setEditElecCur(bill.elecCurrent !== undefined ? bill.elecCurrent : 0)
    setEditWaterPrev(bill.waterPrevious !== undefined ? bill.waterPrevious : 0)
    setEditWaterCur(bill.waterCurrent !== undefined ? bill.waterCurrent : 0)
  }

  const handleSaveEdit = async (e) => {
    e.preventDefault()
    if (!editBillObj) return
    try {
      setSavingEdit(true)
      await billApi.editBill(
        editBillObj.billId,
        editElecCur !== '' ? Number(editElecCur) : null,
        editWaterCur !== '' ? Number(editWaterCur) : null,
        editElecPrev !== '' ? Number(editElecPrev) : null,
        editWaterPrev !== '' ? Number(editWaterPrev) : null
      )
      alert('Chỉnh sửa hóa đơn thành công! Yêu cầu thanh toán mới đã được tạo và gửi cho khách trọ, hóa đơn cũ chuyển sang trạng thái "Đã hủy".')
      setEditBillObj(null)
      if (selectedRoomId) {
        fetchRoomBills(selectedRoomId)
      }
      if (historySelectedRoom) {
        fetchHistoryBills(historySelectedRoom)
      }
    } catch (err) {
      console.error(err)
      alert(err.response?.data?.message || 'Không thể chỉnh sửa hóa đơn.')
    } finally {
      setSavingEdit(false)
    }
  }

  const getStatusBadge = (status) => {
    const key = status?.toLowerCase() || 'unpaid'
    const statusMap = {
      unpaid: { label: 'Chưa thanh toán', bg: 'bg-danger-50 text-danger-600 border border-danger-100' },
      pending_confirm: { label: 'Chờ duyệt', bg: 'bg-warning-50 text-warning-600 border border-warning-100' },
      pending_approval: { label: 'Chờ duyệt', bg: 'bg-warning-50 text-warning-600 border border-warning-100' },
      paid: { label: 'Đã thanh toán', bg: 'bg-accent-50 text-accent-700 border border-accent-100' },
      overdue: { label: 'Quá hạn', bg: 'bg-red-100 text-red-700 border border-red-200' },
      cancelled: { label: 'Đã hủy', bg: 'bg-surface-100 text-surface-500 border border-surface-200' },
    }
    return statusMap[key] || { label: status, bg: 'bg-surface-50 text-surface-600' }
  }

  const handlePrint = () => {
    window.print()
  }

  // ---- Donut Chart (Chart.js style matching Dashboard) ----

  const isBillAlreadyExists = roomBills.some(
    b => Number(b.billingMonth) === Number(month) &&
         Number(b.billingYear) === Number(year) &&
         b.status?.toLowerCase() !== 'cancelled'
  )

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
      <div className="mb-6 print:hidden">
        <h1 className="text-2xl font-bold text-surface-900 flex items-center gap-2">
          <Receipt className="text-primary-600" size={24} />
          Xuất hóa đơn tháng
        </h1>
        <p className="text-sm text-surface-500 mt-1">
          Tạo hóa đơn tiền phòng, điện, nước và dịch vụ hàng tháng từ chỉ số ghi nhận trước đó.
        </p>
      </div>

      {generatedBill ? (
        /* BILL RECEIPT DISPLAY */
        <div className="space-y-6">
          <div className="bg-white border border-surface-200 rounded-3xl p-6 sm:p-8 shadow-xl shadow-surface-100/50 relative overflow-hidden print:border-none print:shadow-none print:p-0">
            {/* Top border decoration */}
            <div className="absolute top-0 left-0 right-0 h-1.5 bg-gradient-to-r from-primary-500 to-accent-400 print:hidden" />

            <div className="flex flex-col sm:flex-row sm:justify-between sm:items-start gap-4 pb-6 border-b border-surface-100">
              <div>
                <span className="text-xs font-semibold uppercase tracking-wider text-surface-400">Hóa đơn dịch vụ</span>
                <h2 className="text-xl font-bold text-surface-950 mt-1">Phòng {rooms.find(r => r.roomId === Number(selectedRoomId))?.roomNumber}</h2>
                <p className="text-sm text-surface-500 mt-0.5">Tháng {month}/{year}</p>
              </div>
              <div className="flex flex-col sm:items-end">
                <span className={`px-3 py-1 rounded-full text-xs font-semibold ${getStatusBadge(generatedBill.status).bg}`}>
                  {getStatusBadge(generatedBill.status).label}
                </span>
                <span className="text-xs text-surface-400 mt-2">Mã hóa đơn: #{generatedBill.billId}</span>
              </div>
            </div>

            {/* Bill Details */}
            <div className="py-6 space-y-4">
              <h3 className="text-sm font-semibold text-surface-900 uppercase tracking-wider">Chi tiết khoản thu</h3>

              <div className="space-y-3">
                {/* Room bill */}
                <div className="flex justify-between items-center text-sm py-2">
                  <div className="flex items-center gap-2.5">
                    <div className="p-1.5 bg-primary-50 text-primary-600 rounded-lg">
                      <FileText size={16} />
                    </div>
                    <div>
                      <p className="font-medium text-surface-800">Tiền thuê phòng</p>
                      <p className="text-xs text-surface-400">Giá phòng cố định hàng tháng</p>
                    </div>
                  </div>
                  <span className="font-semibold text-surface-900">{formatCurrency(generatedBill.roomBill)}</span>
                </div>

                {/* Elec bill */}
                <div className="flex justify-between items-start text-sm py-2">
                  <div className="flex items-start gap-2.5">
                    <div className="p-1.5 bg-warning-50 text-warning-600 rounded-lg mt-0.5">
                      <Zap size={16} />
                    </div>
                    <div>
                      <p className="font-medium text-surface-800">Tiền điện</p>
                      {rooms.find(r => r.roomId === Number(generatedBill.roomId))?.elecKind === 'elec_normal' ? (
                        <p className="text-xs text-surface-400">Tính theo giá điện sinh hoạt (hóa đơn EVN)</p>
                      ) : generatedBill.elecPrevious != null && generatedBill.elecCurrent != null ? (
                        <p className="text-xs text-surface-400">
                          Chỉ số: {Number(generatedBill.elecPrevious)} → {Number(generatedBill.elecCurrent)}
                          {' '}({(Number(generatedBill.elecCurrent) - Number(generatedBill.elecPrevious)).toFixed(1)} kWh)
                          {(generatedBill.elecPriceKwh != null && Number(generatedBill.elecPriceKwh) > 0)
                            ? ` × ${formatCurrency(generatedBill.elecPriceKwh)}/kWh`
                            : (generatedBill.elecAmount != null && Number(generatedBill.elecAmount) > 0)
                              ? ` × ${formatCurrency(generatedBill.elecAmount)}/kWh`
                              : ' × giá sinh hoạt'}
                        </p>
                      ) : (
                        <p className="text-xs text-surface-400">Tính theo chỉ số điện năng tiêu thụ</p>
                      )}
                    </div>
                  </div>
                  <span className="font-semibold text-surface-900 shrink-0 ml-4">{formatCurrency(generatedBill.elecBill)}</span>
                </div>

                {/* Water bill */}
                <div className="flex justify-between items-start text-sm py-2">
                  <div className="flex items-start gap-2.5">
                    <div className="p-1.5 bg-blue-50 text-blue-600 rounded-lg mt-0.5">
                      <Droplets size={16} />
                    </div>
                    <div>
                      <p className="font-medium text-surface-800">Tiền nước</p>
                      {generatedBill.waterPrevious != null && generatedBill.waterCurrent != null ? (
                        <p className="text-xs text-surface-400">
                          Chỉ số: {Number(generatedBill.waterPrevious)} → {Number(generatedBill.waterCurrent)}
                          {' '}({(Number(generatedBill.waterCurrent) - Number(generatedBill.waterPrevious)).toFixed(1)} m³)
                          {(generatedBill.waterPriceM3 != null && Number(generatedBill.waterPriceM3) > 0)
                            ? ` × ${formatCurrency(generatedBill.waterPriceM3)}/m³`
                            : (generatedBill.waterAmount != null && Number(generatedBill.waterAmount) > 0)
                              ? ` × ${formatCurrency(generatedBill.waterAmount)}/m³`
                              : ''}
                        </p>
                      ) : (
                        <p className="text-xs text-surface-400">Tính theo thể tích nước sạch tiêu thụ</p>
                      )}
                    </div>
                  </div>
                  <span className="font-semibold text-surface-900 shrink-0 ml-4">{formatCurrency(generatedBill.waterBill)}</span>
                </div>

                {/* Amenities bill */}
                <div className="flex justify-between items-center text-sm py-2">
                  <div className="flex items-center gap-2.5">
                    <div className="p-1.5 bg-accent-50 text-accent-600 rounded-lg">
                      <Wifi size={16} />
                    </div>
                    <div>
                      <p className="font-medium text-surface-800">Dịch vụ & Tiện ích bổ sung</p>
                      <p className="text-xs text-surface-400">Phí mạng Internet, dọn dẹp, xe cộ...</p>
                    </div>
                  </div>
                  <span className="font-semibold text-surface-900">{formatCurrency(generatedBill.amenityBill)}</span>
                </div>

                {/* Deposit bill — chỉ hiển thị nếu có tiền cọc (tháng đầu) */}
                {generatedBill.depositAmount > 0 && (
                  <div className="flex justify-between items-center text-sm py-2 bg-amber-50 px-3 rounded-xl border border-amber-100">
                    <div className="flex items-center gap-2.5">
                      <div className="p-1.5 bg-amber-100 text-amber-600 rounded-lg">
                        <DollarSign size={16} />
                      </div>
                      <div>
                        <p className="font-medium text-amber-800">Tiền đặt cọc</p>
                        <p className="text-xs text-amber-500">Thu một lần vào tháng đầu tiên của hợp đồng</p>
                      </div>
                    </div>
                    <span className="font-semibold text-amber-700">{formatCurrency(generatedBill.depositAmount)}</span>
                  </div>
                )}
              </div>
            </div>

            {/* Total Section */}
            <div className="pt-6 border-t border-surface-100 flex justify-between items-center">
              <span className="text-base font-bold text-surface-800">Tổng cộng thanh toán</span>
              <span className="text-2xl font-extrabold text-primary-600">{formatCurrency(generatedBill.totalAmount)}</span>
            </div>
          </div>

          {/* Action buttons */}
          <div className="flex flex-col sm:flex-row gap-3 justify-between items-center print:hidden">
            <button
              onClick={handleReset}
              className="w-full sm:w-auto px-5 py-2.5 text-sm font-medium text-surface-700 bg-white border border-surface-200 rounded-xl hover:bg-surface-50 transition-colors"
            >
              Quay lại
            </button>
            <div className="flex gap-2 w-full sm:w-auto">
              <button
                onClick={handlePrint}
                className="flex-1 sm:flex-initial flex items-center justify-center gap-2 px-4 py-2.5 text-sm font-medium text-surface-700 bg-white border border-surface-200 rounded-xl hover:bg-surface-50 transition-colors"
              >
                <Printer size={16} />
                In hóa đơn
              </button>
              <button
                onClick={() => {
                  navigator.clipboard.writeText(
                    `HÓA ĐƠN TIỀN PHÒNG - Tháng ${month}/${year}\n` +
                    `--------------------------------------\n` +
                    `- Tiền phòng: ${formatCurrency(generatedBill.roomBill)}\n` +
                    `- Tiền điện: ${formatCurrency(generatedBill.elecBill)}\n` +
                    `- Tiền nước: ${formatCurrency(generatedBill.waterBill)}\n` +
                    `- Dịch vụ: ${formatCurrency(generatedBill.amenityBill)}\n` +
                    (generatedBill.depositAmount > 0 ? `- Tiền đặt cọc: ${formatCurrency(generatedBill.depositAmount)}\n` : '') +
                    `======================================\n` +
                    `TỔNG CỘNG: ${formatCurrency(generatedBill.totalAmount)}\n` +
                    `- Trạng thái: Chưa thanh toán`
                  )
                  alert('Đã sao chép nội dung hóa đơn vào bộ nhớ tạm!')
                }}
                className="flex-1 sm:flex-initial flex items-center justify-center gap-2 px-4 py-2.5 text-sm font-medium text-white bg-primary-600 hover:bg-primary-700 rounded-xl transition-colors"
              >
                <Share2 size={16} />
                Chia sẻ text
              </button>
            </div>
          </div>
        </div>
      ) : (
        /* GENERATE FORM */
        <div className="bg-white border border-surface-200 rounded-3xl p-6 sm:p-8 shadow-xl shadow-surface-100/50">
          <form onSubmit={handleSubmit} className="space-y-6">
            {error && (
              <div className="p-4 bg-danger-50 text-danger-600 text-sm rounded-xl flex items-start gap-2.5">
                <AlertTriangle size={18} className="shrink-0 mt-0.5" />
                <span>{error}</span>
              </div>
            )}

            {/* Property and Room selection */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
              <div>
                <label className="block text-sm font-medium text-surface-700 mb-1.5 flex items-center gap-1.5">
                  <Building2 size={16} className="text-surface-400" />
                  Khu trọ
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
                  Chọn phòng xuất hóa đơn
                </label>
                <select
                  value={selectedRoomId}
                  onChange={(e) => setSelectedRoomId(e.target.value)}
                  className="w-full px-4 py-2.5 bg-white border border-surface-200 rounded-xl focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 outline-none text-sm transition-all"
                  disabled={!selectedPropertyId}
                  required
                >
                  <option value="">-- Chọn phòng --</option>
                  {rooms.map((r) => {
                    const hasContract = r.status?.toLowerCase() === 'unavailable'
                    return (
                      <option
                        key={r.roomId}
                        value={r.roomId}
                        disabled={!hasContract}
                      >
                        {hasContract
                          ? `Phòng ${r.roomNumber}`
                          : `Phòng ${r.roomNumber} (Chưa có hợp đồng)`}
                      </option>
                    )
                  })}
                </select>
                {selectedPropertyId && rooms.filter(r => r.status?.toLowerCase() === 'unavailable').length === 0 && rooms.length > 0 && (
                  <p className="text-xs text-warning-600 mt-1.5 flex items-center gap-1">
                    <span>⚠️</span> Khu trọ này chưa có phòng nào đang được thuê (chưa ký hợp đồng).
                  </p>
                )}
              </div>
            </div>

            {/* Month and Year */}
            <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
              <div>
                <label className="block text-sm font-medium text-surface-700 mb-1.5 flex items-center gap-1.5">
                  <Calendar size={16} className="text-surface-400" />
                  Tháng thanh toán
                </label>
                <select
                  value={month}
                  onChange={(e) => setMonth(e.target.value)}
                  className="w-full px-4 py-2.5 bg-white border border-surface-200 rounded-xl focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 outline-none text-sm transition-all"
                  required
                >
                  {MONTHS.map((m) => (
                    <option key={m} value={m}>
                      Tháng {m}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-sm font-medium text-surface-700 mb-1.5 flex items-center gap-1.5">
                  <Calendar size={16} className="text-surface-400" />
                  Năm thanh toán
                </label>
                <select
                  value={year}
                  onChange={(e) => setYear(e.target.value)}
                  className="w-full px-4 py-2.5 bg-white border border-surface-200 rounded-xl focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 outline-none text-sm transition-all"
                  required
                >
                  {YEARS.map((y) => (
                    <option key={y} value={y}>
                      Năm {y}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            {/* Ghi nhận chỉ số điện nước trực tiếp */}
            {selectedRoomId && (
              <div className="bg-surface-50 border border-surface-200 rounded-2xl p-5 space-y-4">
                <div className="flex items-center gap-2 pb-2 border-b border-surface-200/60">
                  <Zap size={18} className="text-primary-600" />
                  <h3 className="text-sm font-semibold text-surface-850">
                    Chỉ số điện & nước tháng {month}/{year}
                  </h3>
                </div>

                {fetchingLatest ? (
                  <div className="flex items-center gap-2 text-sm text-surface-500 py-2">
                    <div className="w-4 h-4 border-2 border-primary-600 border-t-transparent rounded-full animate-spin"></div>
                    Đang tìm chỉ số cũ...
                  </div>
                ) : (
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
                    {/* Electricity Readings */}
                    <div className="space-y-3">
                      <h4 className="text-xs font-bold text-surface-500 uppercase tracking-wider">
                        Điện năng {rooms.find(r => r.roomId === Number(selectedRoomId))?.elecKind === 'elec_normal' ? '' : '(kWh)'}
                      </h4>
                      {rooms.find(r => r.roomId === Number(selectedRoomId))?.elecKind === 'elec_normal' ? (
                        <div>
                          <label className="block text-xs font-medium text-surface-600 mb-1">Giá điện sinh hoạt (VNĐ)</label>
                          <input
                            type="number"
                            min="0"
                            step="1000"
                            value={elecTotalCost}
                            onChange={(e) => setElecTotalCost(e.target.value)}
                            className="w-full px-3 py-2 bg-white border border-surface-200 rounded-lg text-sm outline-none focus:border-primary-500"
                            placeholder="VD: 500000"
                            required
                          />
                        </div>
                      ) : (
                        <div className="grid grid-cols-2 gap-3">
                          <div>
                            <label className="block text-xs font-medium text-surface-600 mb-1">Số cũ</label>
                            <input
                              type="number"
                              min="0"
                              step="0.01"
                              value={elecPrevious}
                              onChange={(e) => setElecPrevious(e.target.value)}
                              className="w-full px-3 py-2 bg-white border border-surface-200 rounded-lg text-sm outline-none focus:border-primary-500"
                              placeholder="0"
                            />
                          </div>
                          <div>
                            <label className="block text-xs font-medium text-surface-600 mb-1">Số mới</label>
                            <input
                              type="number"
                              min="0"
                              step="0.01"
                              value={elecCurrent}
                              onChange={(e) => setElecCurrent(e.target.value)}
                              className="w-full px-3 py-2 bg-white border border-surface-200 rounded-lg text-sm outline-none focus:border-primary-500"
                              placeholder="0"
                              required
                            />
                          </div>
                        </div>
                      )}
                    </div>

                    {/* Water Readings */}
                    <div className="space-y-3">
                      <h4 className="text-xs font-bold text-surface-500 uppercase tracking-wider">Nước sạch (m³)</h4>
                      <div className="grid grid-cols-2 gap-3">
                        <div>
                          <label className="block text-xs font-medium text-surface-600 mb-1">Số cũ</label>
                          <input
                            type="number"
                            min="0"
                            step="0.01"
                            value={waterPrevious}
                            onChange={(e) => setWaterPrevious(e.target.value)}
                            className="w-full px-3 py-2 bg-white border border-surface-200 rounded-lg text-sm outline-none focus:border-primary-500"
                            placeholder="0"
                          />
                        </div>
                        <div>
                          <label className="block text-xs font-medium text-surface-600 mb-1">Số mới</label>
                          <input
                            type="number"
                            min="0"
                            step="0.01"
                            value={waterCurrent}
                            onChange={(e) => setWaterCurrent(e.target.value)}
                            className="w-full px-3 py-2 bg-white border border-surface-200 rounded-lg text-sm outline-none focus:border-primary-500"
                            placeholder="0"
                            required
                          />
                        </div>
                      </div>
                    </div>
                  </div>
                )}
              </div>
            )}

            {/* Info card */}
            <div className="bg-surface-50 border border-surface-200 p-4 rounded-2xl flex items-start gap-3">
              <FileText className="text-primary-500 shrink-0 mt-0.5 animate-pulse-soft" size={18} />
              <p className="text-xs text-surface-600 leading-relaxed">
                Hệ thống sẽ tự động tính toán tổng số tiền dựa trên đơn giá điện/nước đã cấu hình cho phòng và tiền thuê cố định hàng tháng.
              </p>
            </div>

            {isBillAlreadyExists && (
              <div className="p-4 bg-warning-50 text-warning-700 text-xs rounded-xl border border-warning-200 flex items-start gap-2.5">
                <AlertTriangle size={18} className="shrink-0 mt-0.5 text-warning-600" />
                <span>
                  <strong>Lưu ý:</strong> Hóa đơn cho Tháng {month}/{year} của phòng này đã được tạo trước đó và đang hoạt động. Bạn không thể tạo trùng lặp hóa đơn.
                </span>
              </div>
            )}

            <div className="flex justify-end pt-4 border-t border-surface-150">
              <button
                type="submit"
                disabled={submitting || isBillAlreadyExists}
                className="w-full sm:w-auto flex items-center justify-center gap-2 px-6 py-3 bg-primary-600 hover:bg-primary-700 disabled:opacity-60 text-white font-semibold rounded-xl transition-all shadow-lg shadow-primary-500/10"
              >
                {submitting ? 'Đang xuất hóa đơn...' : 'Tạo hóa đơn'}
                <ArrowRight size={18} />
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Bill History List */}
      {!generatedBill && selectedRoomId && (
        <div className="mt-8 bg-white border border-surface-200 rounded-3xl p-6 sm:p-8 shadow-xl shadow-surface-100/50">
          <h3 className="text-lg font-bold text-surface-905 mb-4 flex items-center gap-2">
            <FileText className="text-primary-600" size={20} />
            Lịch sử hóa đơn phòng trọ
          </h3>

          {loadingBills ? (
            <div className="flex justify-center items-center py-10">
              <div className="w-6 h-6 border-2 border-primary-600 border-t-transparent rounded-full animate-spin"></div>
            </div>
          ) : roomBills.length === 0 ? (
            <div className="text-center py-8 text-surface-400 text-sm bg-surface-50 rounded-2xl border border-dashed border-surface-200">
              Phòng trọ này chưa có hóa đơn nào được lập.
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm text-surface-600 border-collapse">
                <thead>
                  <tr className="border-b border-surface-150 text-surface-400 font-semibold text-xs uppercase tracking-wider">
                    <th className="py-3 px-4">Kỳ hóa đơn</th>
                    <th className="py-3 px-4">Tổng tiền</th>
                    <th className="py-3 px-4">Trạng thái</th>
                    <th className="py-3 px-4 text-left">Thao tác</th>
                  </tr>
                </thead>
                <tbody>
                  {roomBills.map((b) => (
                    <tr key={b.billId} className="border-b border-surface-100 hover:bg-surface-50/50 transition-colors">
                      <td className="py-4 px-4 font-medium text-surface-850">
                        Tháng {b.billingMonth}/{b.billingYear}
                      </td>
                      <td className="py-4 px-4 font-semibold text-surface-950">
                        {formatCurrency(b.totalAmount)}
                      </td>
                      <td className="py-4 px-4">
                        <span className={`px-2.5 py-0.5 rounded-full text-xs font-semibold whitespace-nowrap ${getStatusBadge(b.status).bg}`}>
                          {getStatusBadge(b.status).label}
                        </span>
                      </td>
                      <td className="py-4 px-4 text-left">
                        <div className="flex items-center justify-start gap-2">
                          {/* Duyệt thanh toán */}
                          {(b.status?.toLowerCase() === 'pending_confirm' || b.status?.toLowerCase() === 'pending_approval') && (
                            <button
                              onClick={() => handleConfirmPayment(b.billId)}
                              className="px-3 py-1 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold rounded-lg shadow-sm transition-colors"
                            >
                              Duyệt thanh toán
                            </button>
                          )}

                          {/* Chi tiết */}
                          <button
                            onClick={() => setGeneratedBill(b)}
                            className="px-3 py-1 bg-surface-100 hover:bg-surface-200 text-surface-700 text-xs font-semibold rounded-lg transition-colors"
                          >
                            Chi tiết
                          </button>

                          {/* Sửa hóa đơn */}
                          <button
                            onClick={() => handleStartEdit(b)}
                            disabled={b.status?.toLowerCase() === 'paid'}
                            className={`px-3 py-1 text-xs font-semibold rounded-lg transition-colors ${b.status?.toLowerCase() === 'paid'
                                ? 'bg-surface-50 text-surface-400 cursor-not-allowed border border-surface-200'
                                : 'bg-primary-50 hover:bg-primary-100 text-primary-700 border border-primary-100'
                              }`}
                          >
                            Sửa
                          </button>

                          {/* Xóa hóa đơn */}
                          <button
                            onClick={() => handleDeleteBill(b.billId)}
                            disabled={b.status?.toLowerCase() === 'paid'}
                            className={`px-3 py-1 text-xs font-semibold rounded-lg transition-colors ${b.status?.toLowerCase() === 'paid'
                                ? 'bg-surface-50 text-surface-400 cursor-not-allowed border border-surface-200'
                                : 'bg-danger-50 hover:bg-danger-100 text-danger-700 border border-danger-100'
                              }`}
                          >
                            Xóa
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* ====== STANDALONE BILL HISTORY SECTION ====== */}
      <div className="mt-10 print:hidden">
        {/* Section Header */}
        <div className="mb-5">
          <h2 className="text-xl font-bold text-surface-900 flex items-center gap-2">
            <History className="text-primary-600" size={22} />
            Lịch sử hóa đơn theo phòng
          </h2>
          <p className="text-sm text-surface-500 mt-1">
            Chọn khu trọ và lọc theo tháng/năm để xem tình trạng hóa đơn của tất cả phòng đang thuê.
          </p>
        </div>

        <div className="bg-white border border-surface-200 rounded-3xl p-6 sm:p-8 shadow-xl shadow-surface-100/50 space-y-6">
          {/* ── Filter row: Property + Month + Year ── */}
          <div className="flex flex-wrap gap-4 items-end">
            <div className="flex-1 min-w-[200px]">
              <label className="block text-sm font-medium text-surface-700 mb-1.5 flex items-center gap-1.5">
                <Building2 size={16} className="text-surface-400" />
                Chọn khu trọ
              </label>
              <select
                value={historyPropertyId}
                onChange={(e) => setHistoryPropertyId(e.target.value)}
                className="w-full px-4 py-2.5 bg-white border border-surface-200 rounded-xl focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 outline-none text-sm transition-all"
              >
                <option value="">-- Chọn khu trọ --</option>
                {properties.map((p) => (
                  <option key={p.propertyId} value={p.propertyId}>{p.name}</option>
                ))}
              </select>
            </div>
            <div className="w-36">
              <label className="block text-sm font-medium text-surface-700 mb-1.5 flex items-center gap-1.5">
                <Calendar size={15} className="text-surface-400" />
                Tháng
              </label>
              <select
                value={historyFilterMonth}
                onChange={(e) => setHistoryFilterMonth(e.target.value)}
                disabled={!historyPropertyId}
                className="w-full px-3 py-2.5 bg-white border border-surface-200 rounded-xl focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 outline-none text-sm transition-all disabled:opacity-50"
              >
                <option value="">-- Tháng --</option>
                {MONTHS.map(m => <option key={m} value={m}>Tháng {m}</option>)}
              </select>
            </div>
            <div className="w-36">
              <label className="block text-sm font-medium text-surface-700 mb-1.5 flex items-center gap-1.5">
                <Calendar size={15} className="text-surface-400" />
                Năm
              </label>
              <select
                value={historyFilterYear}
                onChange={(e) => setHistoryFilterYear(e.target.value)}
                disabled={!historyPropertyId}
                className="w-full px-3 py-2.5 bg-white border border-surface-200 rounded-xl focus:ring-2 focus:ring-primary-500/20 focus:border-primary-500 outline-none text-sm transition-all disabled:opacity-50"
              >
                <option value="">-- Năm --</option>
                {YEARS.map(y => <option key={y} value={y}>Năm {y}</option>)}
              </select>
            </div>
          </div>

          {/* ── 3 Stat Boxes ── */}
          {(() => {
            const isFiltered = !!(historyFilterMonth && historyFilterYear && historyPropertyId)
            const rentedRooms = historyRooms.filter(r => r.status?.toLowerCase() === 'unavailable')
            const total = rentedRooms.length
            const billValues = Object.values(historyRoomBillMap)
            const created = billValues.filter(b => b !== null).length
            const pendingCount = billValues.filter(b => {
              const s = b?.status?.toLowerCase()
              return s === 'pending_confirm' || s === 'pending_approval'
            }).length
            const paidCount = billValues.filter(b => b?.status?.toLowerCase() === 'paid').length
            return (
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                <button
                  type="button"
                  onClick={() => isFiltered && setHistoryStatFilter('all')}
                  className={`rounded-2xl border p-5 pb-3.5 flex flex-col justify-between h-36 text-left transition-all ${
                    isFiltered
                      ? historyStatFilter === 'all'
                        ? 'border-primary-600 bg-primary-50 ring-2 ring-primary-200'
                        : 'border-primary-300 bg-primary-50/50 hover:border-primary-400 hover:bg-primary-50'
                      : 'border-surface-300 bg-surface-50'
                  }`}
                >
                  <div className="flex flex-col gap-1">
                    <span className={`text-xs font-semibold uppercase tracking-wider min-h-[32px] flex items-start ${isFiltered ? 'text-surface-600' : 'text-surface-400'}`}>
                      Số hóa đơn đã tạo
                    </span>
                    <span className={`text-2xl font-extrabold ${isFiltered ? 'text-surface-900' : 'text-surface-300'}`}>
                      {isFiltered ? (historyLoadingAll ? '…' : `${created}/${total}`) : 'N/A'}
                    </span>
                  </div>
                  <span className={`text-xs mt-auto ${isFiltered ? 'text-surface-500' : 'text-surface-300'}`}>
                    Bấm để xem tất cả phòng
                  </span>
                </button>
                <button
                  type="button"
                  onClick={() => isFiltered && setHistoryStatFilter('pending')}
                  className={`rounded-2xl border p-5 pb-3.5 flex flex-col justify-between h-36 text-left transition-all ${
                    isFiltered
                      ? historyStatFilter === 'pending'
                        ? 'border-primary-600 bg-primary-50 ring-2 ring-primary-200'
                        : 'border-primary-300 bg-primary-50/50 hover:border-primary-400 hover:bg-primary-50'
                      : 'border-surface-300 bg-surface-50'
                  }`}
                >
                  <div className="flex flex-col gap-1">
                    <span className={`text-xs font-semibold uppercase tracking-wider min-h-[32px] flex items-start ${isFiltered ? 'text-surface-600' : 'text-surface-400'}`}>
                      Số hóa đơn chờ duyệt
                    </span>
                    <span className={`text-2xl font-extrabold ${isFiltered ? 'text-surface-900' : 'text-surface-300'}`}>
                      {isFiltered ? (historyLoadingAll ? '…' : pendingCount) : 'N/A'}
                    </span>
                  </div>
                  <span className={`text-xs mt-auto ${isFiltered ? 'text-surface-500' : 'text-surface-300'}`}>
                    Bấm để lọc phòng chờ duyệt
                  </span>
                </button>
                <button
                  type="button"
                  onClick={() => isFiltered && setHistoryStatFilter('paid')}
                  className={`rounded-2xl border p-5 pb-3.5 flex flex-col justify-between h-36 text-left transition-all ${
                    isFiltered
                      ? historyStatFilter === 'paid'
                        ? 'border-primary-600 bg-primary-50 ring-2 ring-primary-200'
                        : 'border-primary-300 bg-primary-50/50 hover:border-primary-400 hover:bg-primary-50'
                      : 'border-surface-300 bg-surface-50'
                  }`}
                >
                  <div className="flex flex-col gap-1">
                    <span className={`text-xs font-semibold uppercase tracking-wider min-h-[32px] flex items-start ${isFiltered ? 'text-surface-600' : 'text-surface-400'}`}>
                      Số hóa đơn đã thanh toán
                    </span>
                    <span className={`text-2xl font-extrabold ${isFiltered ? 'text-surface-900' : 'text-surface-300'}`}>
                      {isFiltered ? (historyLoadingAll ? '…' : paidCount) : 'N/A'}
                    </span>
                  </div>
                  <span className={`text-xs mt-auto ${isFiltered ? 'text-surface-500' : 'text-surface-300'}`}>
                    Bấm để lọc phòng đã thanh toán
                  </span>
                </button>
              </div>
            )
          })()}

          {/* Prompt when no filter */}
          {historyPropertyId && (!historyFilterMonth || !historyFilterYear) && !historyLoadingRooms && (
            <div className="text-center py-8 text-surface-400 text-sm bg-surface-50 rounded-2xl border border-dashed border-surface-200">
              Vui lòng chọn <strong>Tháng</strong> và <strong>Năm</strong> để xem tổng hợp hóa đơn.
            </div>
          )}

          {/* ── All-rooms table ── */}
          {historyPropertyId && historyFilterMonth && historyFilterYear && (
            <div className="border-t border-surface-100 pt-5">
              {historyLoadingRooms || historyLoadingAll ? (
                <div className="flex items-center justify-center gap-2 text-sm text-surface-500 py-10">
                  <div className="w-5 h-5 border-2 border-primary-600 border-t-transparent rounded-full animate-spin" />
                  Đang tải dữ liệu...
                </div>
              ) : historyRooms.filter(r => r.status?.toLowerCase() === 'unavailable').length === 0 ? (
                <div className="text-center py-8 text-surface-400 text-sm bg-surface-50 rounded-2xl border border-dashed border-surface-200">
                  {historyRooms.length === 0 ? 'Khu trọ này chưa có phòng nào.' : 'Khu trọ này chưa có phòng nào đang được thuê.'}
                </div>
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-left text-sm text-surface-600 border-collapse">
                    <thead>
                      <tr className="border-b border-surface-150 text-surface-400 font-semibold text-xs uppercase tracking-wider">
                        <th className="py-3 px-4">Phòng</th>
                        <th className="py-3 px-4">Kỳ hóa đơn</th>
                        <th className="py-3 px-4">Tiền phòng</th>
                        <th className="py-3 px-4">Điện</th>
                        <th className="py-3 px-4">Nước</th>
                        <th className="py-3 px-4">Tổng tiền</th>
                        <th className="py-3 px-4">Trạng thái</th>
                        <th className="py-3 px-4 text-left">Thao tác</th>
                      </tr>
                    </thead>
                    <tbody>
                      {historyRooms
                        .filter(r => r.status?.toLowerCase() === 'unavailable')
                        .filter(room => {
                          if (historyStatFilter === 'all') return true
                          const bill = historyRoomBillMap[room.roomId]
                          const sk = bill?.status?.toLowerCase()
                          if (historyStatFilter === 'pending') return sk === 'pending_confirm' || sk === 'pending_approval'
                          if (historyStatFilter === 'paid') return sk === 'paid'
                          return true
                        })
                        .map((room) => {
                          const bill = historyRoomBillMap[room.roomId]
                          const sk = bill?.status?.toLowerCase()
                          let badge
                          if (!bill) badge = { label: 'Chưa tạo hóa đơn', bg: 'bg-surface-100 text-surface-500 border border-surface-200' }
                          else if (sk === 'unpaid') badge = { label: 'Chờ thanh toán', bg: 'bg-danger-50 text-danger-600 border border-danger-100' }
                          else if (sk === 'pending_confirm' || sk === 'pending_approval') badge = { label: 'Chờ duyệt', bg: 'bg-warning-50 text-warning-600 border border-warning-100' }
                          else if (sk === 'paid') badge = { label: 'Thanh toán thành công', bg: 'bg-accent-50 text-accent-700 border border-accent-100' }
                          else badge = getStatusBadge(bill?.status)
                          return (
                            <tr key={room.roomId} className="border-b border-surface-100 hover:bg-surface-50/50 transition-colors">
                              <td className="py-3.5 px-4 font-semibold text-surface-900">Phòng {room.roomNumber}</td>
                              <td className="py-3.5 px-4 font-medium text-surface-700">
                                {bill ? `Tháng ${bill.billingMonth}/${bill.billingYear}` : <span className="text-surface-400 italic">—</span>}
                              </td>
                              <td className="py-3.5 px-4">{bill ? formatCurrency(bill.roomBill) : <span className="text-surface-300">—</span>}</td>
                              <td className="py-3.5 px-4">{bill ? formatCurrency(bill.elecBill) : <span className="text-surface-300">—</span>}</td>
                              <td className="py-3.5 px-4">{bill ? formatCurrency(bill.waterBill) : <span className="text-surface-300">—</span>}</td>
                              <td className="py-3.5 px-4 font-semibold text-surface-950">{bill ? formatCurrency(bill.totalAmount) : <span className="text-surface-300">—</span>}</td>
                              <td className="py-3.5 px-4">
                                <span className={`px-2.5 py-0.5 rounded-full text-xs font-semibold whitespace-nowrap ${badge.bg}`}>{badge.label}</span>
                              </td>
                              <td className="py-3.5 px-4 text-left">
                                {bill ? (
                                  <div className="flex items-center justify-start gap-2">
                                    {(sk === 'pending_confirm' || sk === 'pending_approval') && (
                                      <button
                                        onClick={async () => {
                                          if (!window.confirm('Xác nhận khách thuê đã thanh toán hóa đơn này?')) return
                                          try {
                                            await billApi.updateBillStatus(bill.billId, 'paid')
                                            alert('Đã xác nhận thanh toán!')
                                            fetchAllRoomBills(historyRooms, historyFilterMonth, historyFilterYear)
                                          } catch { alert('Không thể xác nhận thanh toán.') }
                                        }}
                                        className="px-3 py-1 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold rounded-lg shadow-sm transition-colors"
                                      >Duyệt TT</button>
                                    )}
                                    <button
                                      onClick={() => setGeneratedBill(bill)}
                                      className="px-3 py-1 bg-surface-100 hover:bg-surface-200 text-surface-700 text-xs font-semibold rounded-lg transition-colors"
                                    >Chi tiết</button>
                                    {sk === 'unpaid' && (
                                      <>
                                        <button
                                          onClick={() => handleStartEdit(bill)}
                                          className="px-3 py-1 text-xs font-semibold rounded-lg transition-colors bg-primary-50 hover:bg-primary-100 text-primary-700 border border-primary-100"
                                        >Sửa</button>
                                        <button
                                          onClick={() => handleDeleteBill(bill.billId)}
                                          className="px-3 py-1 text-xs font-semibold rounded-lg transition-colors bg-danger-50 hover:bg-danger-100 text-danger-700 border border-danger-100"
                                        >Xóa</button>
                                      </>
                                    )}
                                  </div>
                                ) : (
                                  <span className="text-xs text-surface-400 italic">Chưa có hóa đơn</span>
                                )}
                              </td>
                            </tr>
                          )
                        })}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          )}
        </div>
      </div>

      {/* EDIT BILL MODAL */}
      {editBillObj && (
        <div className="fixed inset-0 z-50 bg-black/60 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl border border-surface-200 max-w-md w-full overflow-hidden shadow-2xl animate-scale-up">
            {/* Modal Title */}
            <div className="flex justify-between items-center px-6 py-4 border-b border-surface-100">
              <h3 className="font-bold text-surface-950 flex items-center gap-2">
                <FileText className="text-primary-600" size={20} />
                Chỉnh sửa hóa đơn - Tháng {editBillObj.billingMonth}/{editBillObj.billingYear}
              </h3>
              <button
                onClick={() => setEditBillObj(null)}
                className="p-1 hover:bg-surface-100 rounded-lg text-surface-450 transition-colors"
              >
                <X size={20} />
              </button>
            </div>

            {/* Modal Content */}
            <form onSubmit={handleSaveEdit} className="p-6 space-y-5">
              <div className="p-4 bg-warning-50 text-warning-700 text-xs rounded-xl border border-warning-200 flex items-start gap-2.5">
                <AlertTriangle size={18} className="shrink-0 mt-0.5 text-warning-600" />
                <span>
                  <strong>Lưu ý:</strong> Khi lưu thay đổi, hệ thống sẽ tạo một yêu cầu thanh toán mới với chỉ số mới, và chuyển hóa đơn hiện tại sang trạng thái <strong>"Đã hủy"</strong>.
                </span>
              </div>

              {/* Electricity Readings */}
              <div className="space-y-3">
                <h4 className="text-xs font-bold text-surface-500 uppercase tracking-wider flex items-center gap-1">
                  <Zap size={14} className="text-warning-500" />
                  Điện năng (kWh)
                </h4>
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-medium text-surface-600 mb-1">Số cũ</label>
                    <input
                      type="number"
                      min="0"
                      step="0.01"
                      value={editElecPrev}
                      onChange={(e) => setEditElecPrev(e.target.value)}
                      className="w-full px-3 py-2 bg-white border border-surface-200 rounded-lg text-sm outline-none focus:border-primary-500"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-medium text-surface-600 mb-1">Số mới</label>
                    <input
                      type="number"
                      min="0"
                      step="0.01"
                      value={editElecCur}
                      onChange={(e) => setEditElecCur(e.target.value)}
                      className="w-full px-3 py-2 bg-white border border-surface-200 rounded-lg text-sm outline-none focus:border-primary-500"
                      required
                    />
                  </div>
                </div>
              </div>

              {/* Water Readings */}
              <div className="space-y-3">
                <h4 className="text-xs font-bold text-surface-500 uppercase tracking-wider flex items-center gap-1">
                  <Droplets size={14} className="text-blue-500" />
                  Nước sạch (m³)
                </h4>
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-medium text-surface-600 mb-1">Số cũ</label>
                    <input
                      type="number"
                      min="0"
                      step="0.01"
                      value={editWaterPrev}
                      onChange={(e) => setEditWaterPrev(e.target.value)}
                      className="w-full px-3 py-2 bg-white border border-surface-200 rounded-lg text-sm outline-none focus:border-primary-500"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-medium text-surface-600 mb-1">Số mới</label>
                    <input
                      type="number"
                      min="0"
                      step="0.01"
                      value={editWaterCur}
                      onChange={(e) => setEditWaterCur(e.target.value)}
                      className="w-full px-3 py-2 bg-white border border-surface-200 rounded-lg text-sm outline-none focus:border-primary-500"
                      required
                    />
                  </div>
                </div>
              </div>

              {/* Actions */}
              <div className="flex gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setEditBillObj(null)}
                  className="flex-1 px-4 py-2.5 text-sm font-semibold text-surface-700 bg-white border border-surface-200 rounded-xl hover:bg-surface-50 transition-colors"
                >
                  Hủy
                </button>
                <button
                  type="submit"
                  disabled={savingEdit}
                  className="flex-1 flex items-center justify-center gap-1.5 px-4 py-2.5 text-sm font-bold text-white bg-primary-600 hover:bg-primary-750 disabled:opacity-60 rounded-xl shadow-lg shadow-primary-500/10 transition-colors"
                >
                  {savingEdit ? 'Đang lưu...' : 'Lưu & Gửi lại'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}
