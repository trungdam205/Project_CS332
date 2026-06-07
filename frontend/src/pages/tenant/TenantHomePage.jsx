import { useState, useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import { postApi } from '../../api/postApi'
import { roomApi } from '../../api/roomApi'
import { propertyApi } from '../../api/propertyApi'
import { chatApi } from '../../api/chatApi'
import { amenityApi } from '../../api/amenityApi'
import { getAssetUrl } from '../../api/axiosInstance'
import { useAuth } from '../../context/AuthContext'
import { useFavorites } from '../../context/FavoritesContext'
import { formatCurrency } from '../../utils/formatCurrency'
import { formatDate } from '../../utils/formatDate'
import LoadingSpinner from '../../components/ui/LoadingSpinner'
import AuthModal from '../../components/auth/AuthModal'
import AmenityIcon from '../../components/ui/AmenityIcon'

// ===================== INLINE ICONS =====================
const BedIcon = () => <svg width="15" height="15" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2"><path strokeLinecap="round" strokeLinejoin="round" d="M3 12V7a1 1 0 011-1h6v6M3 12h18M3 12v5m18-5V7a1 1 0 00-1-1h-6v6m6 0v5" /></svg>;
const BathIcon = () => <svg width="15" height="15" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2"><path strokeLinecap="round" strokeLinejoin="round" d="M4 12h16M4 12a2 2 0 01-2-2V6a2 2 0 012-2h3m13 8v3a2 2 0 01-2 2H5a2 2 0 01-2-2v-3" /></svg>;
const WifiIcon = () => <svg width="15" height="15" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2"><path strokeLinecap="round" strokeLinejoin="round" d="M8.111 16.404a5.5 5.5 0 017.778 0M12 20h.01m-7.08-7.071c3.904-3.905 10.236-3.905 14.14 0M1.394 9.393c5.857-5.857 15.355-5.857 21.213 0" /></svg>;

const PRICE_RANGES = [
  { label: "Dưới 3 triệu", min: 0, max: 3000000 },
  { label: "3 – 7 triệu", min: 3000000, max: 7000000 },
  { label: "Trên 7 triệu", min: 7000000, max: Infinity },
]

const getAmenityEmoji = (iconName) => {
  const emojis = {
    ac_unit: '❄️',
    hot_tub: '🚿',
    kitchen: '🧊',
    local_laundry_service: '🧺',
    wifi: '📶',
    two_wheeler: '🛵',
    directions_car: '🚗',
    balcony: '🌅',
    security: '🛡️',
    videocam: '📹',
    elevator: '🛗',
    stairs: '🪜'
  }
  return emojis[iconName] || '🏠'
}

// Local in-memory caching to avoid N+1 duplicate database requests for property details
const propertyCache = {}

// ===================== SEARCH ALGORITHMS =====================
const removeAccents = (str) => {
  if (!str) return ''
  return str.normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/g, 'd').replace(/Đ/g, 'D')
}

const getLevenshteinDistance = (a, b) => {
  if (a.length === 0) return b.length
  if (b.length === 0) return a.length
  const matrix = []
  for (let i = 0; i <= b.length; i++) matrix[i] = [i]
  for (let j = 0; j <= a.length; j++) matrix[0][j] = j
  for (let i = 1; i <= b.length; i++) {
    for (let j = 1; j <= a.length; j++) {
      if (b.charAt(i - 1) === a.charAt(j - 1)) {
        matrix[i][j] = matrix[i - 1][j - 1]
      } else {
        matrix[i][j] = Math.min(
          matrix[i - 1][j - 1] + 1,
          matrix[i][j - 1] + 1,
          matrix[i - 1][j] + 1
        )
      }
    }
  }
  return matrix[b.length][a.length]
}

const fuzzyMatch = (query, targetText) => {
  if (!targetText) return false
  const t = targetText.toLowerCase()
  if (t.includes(query)) return true

  const normQ = removeAccents(query)
  const normT = removeAccents(t)
  if (normT.includes(normQ)) return true

  const qWords = normQ.split(/\s+/).filter(w => w.length > 0)
  if (qWords.length === 0) return true

  const tWords = normT.split(/\s+/).filter(w => w.length > 0)

  // Nếu truy vấn có nhiều từ (VD: "cầu giấy"), yêu cầu tất cả các từ phải xuất hiện trong văn bản mục tiêu
  // dưới dạng khớp chuỗi con (substring) để tránh việc khoảng cách Levenshtein khớp sai các từ phổ biến như "các", "giá".
  if (qWords.length > 1) {
    return qWords.every(qw => tWords.some(tw => tw.includes(qw)))
  }

  // Nếu truy vấn chỉ có 1 từ, áp dụng tìm kiếm fuzzy bằng Levenshtein
  const qw = qWords[0]
  if (qw.length <= 2) {
    return tWords.includes(qw)
  } else {
    const maxDist = qw.length <= 4 ? 1 : 2
    return tWords.some(tw => getLevenshteinDistance(qw, tw) <= maxDist || tw.includes(qw))
  }
}

export default function TenantHomePage() {
  const navigate = useNavigate()
  const { user, setUser } = useAuth()
  const { favorites, isFavorite, addFavorite, removeFavorite, maxFavorites } = useFavorites()

  // State
  const [posts, setPosts] = useState([])
  const [loading, setLoading] = useState(true)
  const [search, setSearch] = useState('')
  const [priceFrom, setPriceFrom] = useState('')
  const [priceTo, setPriceTo] = useState('')
  const [checkedRanges, setCheckedRanges] = useState([])
  const [bedroomFilter, setBedroomFilter] = useState(0)
  const [sortBy, setSortBy] = useState('default')
  const [page, setPage] = useState(1)
  const PER_PAGE = 5

  // Amenity filter state
  const [allAmenities, setAllAmenities] = useState([])
  const [selectedAmenities, setSelectedAmenities] = useState([])

  // Toast state
  const [favToast, setFavToast] = useState(null) // { type: 'success'|'warn'|'remove', msg }

  const showFavToast = (type, msg) => {
    setFavToast({ type, msg })
    setTimeout(() => setFavToast(null), 2800)
  }

  const handleToggleFavorite = (item) => {
    if (!user) {
      setIsAuthModalOpen(true)
      return
    }
    if (isFavorite(item.postId)) {
      removeFavorite(item.postId)
      showFavToast('remove', 'Đã xóa khỏi danh sách yêu thích')
    } else {
      const success = addFavorite(item)
      if (success) {
        showFavToast('success', 'Đã thêm vào danh sách yêu thích ❤️')
      } else {
        showFavToast('warn', `Danh sách yêu thích đã đạt giới hạn ${maxFavorites} phòng`)
      }
    }
  }

  // Auth intercept state
  const [isAuthModalOpen, setIsAuthModalOpen] = useState(false)
  const [pendingPostForChat, setPendingPostForChat] = useState(null)

  // Redirect owner to dashboard
  useEffect(() => {
    if (user && (user.role?.toLowerCase() === 'owner' || user.role?.toLowerCase() === 'role_owner')) {
      navigate('/owner/dashboard')
    }
  }, [user, navigate])

  useEffect(() => {
    fetchActivePosts()
    fetchAmenities()
  }, [])

  const fetchAmenities = async () => {
    try {
      const res = await amenityApi.getAll()
      const data = res.data?.data ?? res.data
      setAllAmenities(Array.isArray(data) ? data : [])
    } catch (err) {
      console.error('Failed to load amenities:', err)
    }
  }

  const fetchActivePosts = async () => {
    setLoading(true)
    try {
      // 1. Fetch active posts
      const res = await postApi.getAll('active')
      const rawData = res.data?.data !== undefined ? res.data.data : res.data
      const postsData = Array.isArray(rawData) ? rawData : []

      // 2. Fetch room & property details in parallel with batch optimization
      const postsWithDetails = await Promise.all(
        postsData.map(async (post) => {
          let room = null
          let property = null

          if (post.roomId) {
            try {
              // Fetch room
              const roomRes = await roomApi.getById(post.roomId)
              room = roomRes.data?.data || roomRes.data

              // Fetch property using in-memory cache to prevent duplicate calls
              if (room?.propertyId) {
                const propId = room.propertyId
                if (propertyCache[propId]) {
                  property = propertyCache[propId]
                } else {
                  const propRes = await propertyApi.getById(propId)
                  property = propRes.data?.data || propRes.data
                  propertyCache[propId] = property
                }
              }
            } catch (err) {
              console.error(`Failed to load details for roomId ${post.roomId}:`, err)
            }
          }
          return { ...post, room, property }
        })
      )

      // Filter out posts that don't have a valid room object (sanity check)
      setPosts(postsWithDetails.filter(p => p.room !== null))
    } catch (err) {
      console.error('Failed to load active posts:', err)
    } finally {
      setLoading(false)
    }
  }

  // Handle price range checkbox toggling
  const toggleRange = (idx) => {
    setCheckedRanges((prev) =>
      prev.includes(idx) ? prev.filter((i) => i !== idx) : [...prev, idx]
    )
    setPage(1)
  }

  // Toggle amenity checkbox
  const toggleAmenity = (id) => {
    setSelectedAmenities((prev) =>
      prev.includes(id) ? prev.filter((a) => a !== id) : [...prev, id]
    )
    setPage(1)
  }

  // Clear all filters
  const clearFilters = () => {
    setCheckedRanges([])
    setPriceFrom('')
    setPriceTo('')
    setBedroomFilter(0)
    setSearch('')
    setSortBy('default')
    setSelectedAmenities([])
    setPage(1)
  }

  // Map room capacity to bedroom count estimate based on property type
  const getBedrooms = (room, property) => {
    if (!room) return 1
    if (room.bedrooms && room.bedrooms > 0) {
      return room.bedrooms
    }
    const type = property?.type?.toLowerCase()
    
    // Studio và Chung cư mini mặc định chỉ có 1 phòng ngủ
    if (type === 'studio' || type === 'mini_apartment') {
      return 1
    }
    
    // Chung cư (apartment) và Nhà nguyên căn (house) ước lượng theo sức chứa
    if (room.maxCapacity <= 2) return 1
    if (room.maxCapacity <= 4) return 2
    return 3
  }

  // Contact / chat handler
  const handleContact = async (post, currentUser = user) => {
    const ownerId = post.property?.ownerId
    if (!ownerId) {
      alert('Không tìm thấy thông tin chủ nhà để nhắn tin.')
      return
    }

    if (!currentUser) {
      setPendingPostForChat(post)
      setIsAuthModalOpen(true)
      return
    }

    try {
      const res = await chatApi.getOrCreate({ receiverId: ownerId, postId: null })
      const conversation = res.data?.data || res.data
      navigate('/chat', {
        state: {
          conversationId: conversation?.conversationId,
          autoSendPostId: post.postId,
        },
      })
    } catch (err) {
      const errorMsg = err.response?.data?.message || '';
      if (err.response?.status === 401 || err.response?.status === 403 || errorMsg.includes('Token') || errorMsg.includes('hết hạn')) {
        localStorage.clear()
        setUser(null)
        setIsAuthModalOpen(true)
      } else {
        alert(errorMsg || 'Không thể tạo cuộc trò chuyện.')
      }
    }
  }

  // Filtering logic
  let filtered = posts.filter((item) => {
    const room = item.room
    const prop = item.property
    if (!room) return false

    // 1. Text Search (title, description, address, property name, room number)
    if (search) {
      const q = search.toLowerCase()

      const titleMatch = fuzzyMatch(q, item.title)
      const descMatch = fuzzyMatch(q, item.description)
      const propMatch = fuzzyMatch(q, room.propertyName)
      const roomNumMatch = fuzzyMatch(q, room.roomNumber)

      const streetMatch = fuzzyMatch(q, prop?.street)
      const wardMatch = fuzzyMatch(q, prop?.ward)
      const districtMatch = fuzzyMatch(q, prop?.district)
      const cityMatch = fuzzyMatch(q, prop?.city)

      if (
        !titleMatch &&
        !descMatch &&
        !propMatch &&
        !roomNumMatch &&
        !streetMatch &&
        !wardMatch &&
        !districtMatch &&
        !cityMatch
      ) {
        return false
      }
    }

    // 2. Price Inputs
    const price = room.basePrice ? Number(room.basePrice) : 0
    const from = priceFrom ? Number(priceFrom.replace(/\D/g, '')) : 0
    const to = priceTo ? Number(priceTo.replace(/\D/g, '')) : Infinity
    if (price < from || price > to) return false

    // 3. Price Checkboxes
    if (checkedRanges.length > 0) {
      const matchesRange = checkedRanges.some((idx) => {
        const range = PRICE_RANGES[idx]
        return price >= range.min && price < range.max
      })
      if (!matchesRange) return false
    }

    // 4. Bedrooms
    if (bedroomFilter > 0) {
      const roomBeds = getBedrooms(room, prop)
      if (bedroomFilter === 4) {
        if (roomBeds <= 3) return false
      } else {
        if (roomBeds !== bedroomFilter) return false
      }
    }

    // 5. Amenities – room must have ALL selected amenities
    if (selectedAmenities.length > 0) {
      const roomAmenityIds = (room.amenities || []).map((a) => a.amenityId)
      const hasAll = selectedAmenities.every((id) => roomAmenityIds.includes(id))
      if (!hasAll) return false
    }

    return true
  })

  // Sorting logic
  if (sortBy === 'asc') {
    filtered = [...filtered].sort((a, b) => Number(a.room?.basePrice) - Number(b.room?.basePrice))
  } else if (sortBy === 'desc') {
    filtered = [...filtered].sort((a, b) => Number(b.room?.basePrice) - Number(a.room?.basePrice))
  }

  // Pagination
  const totalPages = Math.ceil(filtered.length / PER_PAGE)
  const paged = filtered.slice((page - 1) * PER_PAGE, page * PER_PAGE)

  // Construct formatted address
  const getDisplayAddress = (prop) => {
    if (!prop) return 'Đang tải địa chỉ...'
    const parts = [prop.street, prop.ward, prop.district, prop.city].filter(Boolean)
    return parts.join(', ')
  }

  return (
    <div className="animate-fade-in max-w-7xl mx-auto px-4 py-8">
      {/* ── Favorites Toast ── */}
      {favToast && (
        <div className={`fixed bottom-6 left-1/2 -translate-x-1/2 z-50 flex items-center gap-2.5 px-5 py-3 rounded-2xl shadow-lg text-sm font-semibold transition-all animate-fade-in ${
          favToast.type === 'success' ? 'bg-emerald-600 text-white' :
          favToast.type === 'warn' ? 'bg-rose-600 text-white' :
          'bg-surface-700 text-white'
        }`}>
          {favToast.type === 'success' && <span>✅</span>}
          {favToast.type === 'warn' && <span>⚠️</span>}
          {favToast.type === 'remove' && <span>🗑️</span>}
          {favToast.msg}
        </div>
      )}
      {/* ── Search Bar ── */}
      <div className="w-full max-w-xl mx-auto mb-10">
        <div className="flex items-center bg-white border border-surface-200 rounded-full px-5 py-2 shadow-sm focus-within:ring-2 focus-within:ring-primary-500/20 transition-all">
          <input
            type="text"
            value={search}
            onChange={(e) => {
              setSearch(e.target.value)
              setPage(1)
            }}
            placeholder="Tìm Kiếm"
            className="w-full bg-transparent focus:outline-none placeholder:text-surface-400 text-sm py-2"
          />
          <button className="p-2.5 bg-primary-600 hover:bg-primary-700 text-white rounded-full transition-all shrink-0 ml-2 cursor-pointer shadow-sm">
            <svg width="15" height="15" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2.5">
              <path strokeLinecap="round" strokeLinejoin="round" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
            </svg>
          </button>
        </div>
      </div>

      <div className="flex flex-col md:flex-row gap-8 items-start">
        {/* ── Left Filter Panel ── */}
        <aside className="w-full md:w-56 shrink-0 bg-white rounded-2xl border border-surface-200 p-5 shadow-sm sticky top-20">
          <p className="text-xs font-bold text-surface-400 uppercase tracking-wider mb-4">Lọc theo giá</p>
          
          {/* Price Range inputs with red borders */}
          <div className="grid grid-cols-2 gap-3 mb-5">
            <div>
              <span className="text-[10px] font-semibold text-surface-400 block mb-1">From</span>
              <input
                type="text"
                placeholder="0đ"
                value={priceFrom}
                onChange={(e) => {
                  setPriceFrom(e.target.value)
                  setPage(1)
                }}
                className="w-full border-1.5 border-primary-600 rounded-xl px-2.5 py-1.5 text-xs font-medium text-surface-900 focus:outline-none focus:ring-2 focus:ring-primary-500/20"
              />
            </div>
            <div>
              <span className="text-[10px] font-semibold text-surface-400 block mb-1">To</span>
              <input
                type="text"
                placeholder="20.000.000đ"
                value={priceTo}
                onChange={(e) => {
                  setPriceTo(e.target.value)
                  setPage(1)
                }}
                className="w-full border-1.5 border-primary-600 rounded-xl px-2.5 py-1.5 text-xs font-medium text-surface-900 focus:outline-none focus:ring-2 focus:ring-primary-500/20"
              />
            </div>
          </div>

          {/* Checkboxes with pink accent */}
          <div className="border-t border-surface-100 py-4 space-y-2">
            <p className="text-xs font-bold text-surface-400 uppercase tracking-wider mb-2">Khoảng giá</p>
            {PRICE_RANGES.map((r, i) => (
              <label
                key={i}
                className="flex items-center gap-3.5 cursor-pointer text-xs font-medium text-surface-600 hover:text-primary-600 transition-colors"
              >
                <input
                  type="checkbox"
                  checked={checkedRanges.includes(i)}
                  onChange={() => toggleRange(i)}
                  className="accent-primary-500 w-4 h-4 rounded"
                />
                {r.label}
              </label>
            ))}
          </div>

          {/* Bedroom Filter buttons */}
          <div className="border-t border-surface-100 py-4">
            <p className="text-xs font-bold text-surface-400 uppercase tracking-wider mb-3">Số phòng ngủ</p>
            <div className="flex flex-wrap gap-2">
              {[0, 1, 2, 3, 4].map((n) => (
                <button
                  key={n}
                  onClick={() => {
                    setBedroomFilter(n)
                    setPage(1)
                  }}
                  className={`px-3 py-1.5 text-[11px] font-bold rounded-xl transition-all cursor-pointer ${
                    bedroomFilter === n
                      ? 'bg-primary-600 text-white shadow-sm'
                      : 'bg-surface-50 text-surface-600 hover:bg-surface-100'
                  }`}
                >
                  {n === 0 ? 'Tất cả' : n === 4 ? 'Nhiều hơn 3 PN' : `${n} PN`}
                </button>
              ))}
            </div>
          </div>

          {/* Sorting Option */}
          <div className="border-t border-surface-100 py-4">
            <p className="text-xs font-bold text-surface-400 uppercase tracking-wider mb-2">Sắp xếp</p>
            <select
              value={sortBy}
              onChange={(e) => {
                setSortBy(e.target.value)
                setPage(1)
              }}
              className="w-full bg-surface-50 border border-surface-200 rounded-xl px-3 py-2 text-xs text-surface-700 focus:outline-none focus:ring-2 focus:ring-primary-500/20 cursor-pointer"
            >
              <option value="default">Mặc định</option>
              <option value="asc">Giá tăng dần</option>
              <option value="desc">Giá giảm dần</option>
            </select>
          </div>

          {/* Amenity Filter Checkboxes */}
          {allAmenities.length > 0 && (
            <div className="border-t border-surface-100 py-4">
              <p className="text-xs font-bold text-surface-400 uppercase tracking-wider mb-3">Tiện ích</p>
              <div className="space-y-2">
                {allAmenities.map((amenity) => (
                  <label
                    key={amenity.amenityId}
                    className="flex items-center gap-2.5 cursor-pointer text-xs font-medium text-surface-600 hover:text-primary-600 transition-colors"
                  >
                    <input
                      type="checkbox"
                      checked={selectedAmenities.includes(amenity.amenityId)}
                      onChange={() => toggleAmenity(amenity.amenityId)}
                      className="accent-primary-500 w-3.5 h-3.5 rounded shrink-0"
                    />
                    <AmenityIcon iconName={amenity.icon} size={13} showBg={false} />
                    <span className="truncate">{amenity.name}</span>
                  </label>
                ))}
              </div>
            </div>
          )}

          {(checkedRanges.length > 0 || priceFrom || priceTo || bedroomFilter > 0 || search || sortBy !== 'default' || selectedAmenities.length > 0) && (
            <button
              onClick={clearFilters}
              className="w-full mt-2 py-2 text-xs font-bold text-primary-600 hover:text-white border border-primary-600 hover:bg-primary-600 rounded-xl transition-all cursor-pointer"
            >
              ✕ Xóa bộ lọc
            </button>
          )}
        </aside>

        {/* ── Right Content List ── */}
        <section className="flex-1 space-y-5 w-full">
          <div className="flex items-center justify-between text-xs text-surface-400 mb-1">
            <p>Tìm thấy <strong className="text-primary-600 font-bold">{filtered.length}</strong> bài đăng</p>
          </div>

          {loading ? (
            <div className="py-20">
              <LoadingSpinner text="Đang tải các phòng..." />
            </div>
          ) : paged.length === 0 ? (
            <div className="text-center py-20 bg-white rounded-3xl border border-surface-200 shadow-sm">
              <span className="text-4xl">🔍</span>
              <h3 className="font-bold text-surface-800 mt-3 text-sm">Không tìm thấy bài đăng nào phù hợp</h3>
              <p className="text-xs text-surface-400 mt-1">Hãy thử chỉnh sửa hoặc xóa bộ lọc để xem các kết quả khác</p>
              <button
                onClick={clearFilters}
                className="mt-4 px-5 py-2 bg-primary-600 hover:bg-primary-700 text-white font-semibold rounded-xl text-xs shadow-sm cursor-pointer"
              >
                Xóa bộ lọc
              </button>
            </div>
          ) : (
            <div className="space-y-4">
              {paged.map((item) => {
                const room = item.room
                const coverImage = item.images?.length > 0
                  ? getAssetUrl(item.images.sort((a, b) => a.sortOrder - b.sortOrder)[0]?.postImageUrl)
                  : null

                // Estimate beds and baths
                const beds = getBedrooms(room, item.property)
                const baths = room?.maxCapacity > 3 ? 2 : 1
                const hasWifi = room?.amenities?.some(a => a.amenityName?.toLowerCase().includes('wifi') || a.amenityName?.toLowerCase().includes('internet')) || true

                return (
                  <div
                    key={item.postId}
                    className="bg-white rounded-3xl border border-surface-200 overflow-hidden hover:shadow-lg transition-shadow p-5 flex flex-col md:flex-row gap-5 shadow-sm"
                  >
                    {/* Image */}
                    {coverImage ? (
                      <img
                        src={coverImage}
                        alt={item.title}
                        className="w-full md:w-56 h-40 object-cover rounded-2xl shrink-0"
                      />
                    ) : (
                      <div className="w-full md:w-56 h-40 bg-surface-100 border border-surface-200 rounded-2xl flex flex-col items-center justify-center text-surface-400 shrink-0 select-none">
                        <svg className="w-8 h-8 text-surface-300 mb-1" fill="none" viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
                          <path strokeLinecap="round" strokeLinejoin="round" d="M4 16l4.586-4.586a2 2 0 012.828 0L16 16m-2-2l1.586-1.586a2 2 0 012.828 0L20 14m-6-6h.01M6 20h12a2 2 0 002-2V6a2 2 0 00-2-2H6a2 2 0 00-2 2v12a2 2 0 002 2z" />
                        </svg>
                        <span className="text-[10px] font-semibold text-surface-400">Không có hình ảnh</span>
                      </div>
                    )}

                    {/* Details in the Center */}
                    <div className="flex-1 flex flex-col justify-between min-w-0">
                      <div>
                        <h3 className="font-bold text-base text-surface-900 line-clamp-2 leading-snug mb-1">
                          {item.title}
                        </h3>
                        
                        <p className="text-xs text-surface-500 font-medium mb-3">
                          {getDisplayAddress(item.property)}
                        </p>

                        {/* Meta items */}
                        <div className="flex items-center gap-2 text-surface-500 text-xs font-semibold mb-3 flex-wrap">
                          <span className="flex items-center gap-1.5 bg-surface-50 text-surface-650 px-2.5 py-1 rounded-xl border border-surface-200">
                            <BedIcon /> {beds} phòng ngủ
                          </span>
                          {room?.amenities && room.amenities.slice(0, 3).map((amt) => (
                            <span key={amt.amenityId} className="flex items-center gap-1.5 bg-surface-50 text-surface-650 px-2.5 py-1 rounded-xl border border-surface-200">
                              <AmenityIcon iconName={amt.icon} size={12} showBg={false} />
                              {amt.name}
                            </span>
                          ))}
                        </div>
                      </div>

                      <div className="flex flex-wrap items-center gap-3.5">
                        <span className="px-3 py-1 bg-primary-600 text-white rounded-full text-[10px] font-bold tracking-wide">
                          Ngày đăng: {item.publishedAt ? formatDate(item.publishedAt) : '28/11/2021'}
                        </span>
                        <p className="text-xs text-surface-500 font-medium">
                          từ <strong className="text-primary-600 text-base font-bold ml-1">{formatCurrency(room?.basePrice)}</strong>/tháng
                        </p>
                      </div>
                    </div>

                    {/* Stacked Action Buttons on the Right */}
                    <div className="flex flex-row md:flex-col gap-2 justify-center items-stretch shrink-0 w-full md:w-32">
                      <button
                        onClick={() => handleContact(item)}
                        className="flex-1 px-5 py-2.5 bg-primary-600 hover:bg-primary-700 text-white text-xs font-bold rounded-full transition-all cursor-pointer text-center"
                      >
                        Liên hệ
                      </button>
                      <button
                        onClick={() => navigate(`/tenant/posts/${item.postId}`)}
                        className="flex-1 px-5 py-2.5 bg-primary-600 hover:bg-primary-700 text-white text-xs font-bold rounded-full transition-all cursor-pointer text-center"
                      >
                        Chi tiết
                      </button>
                      <button
                        onClick={() => handleToggleFavorite(item)}
                        title={isFavorite(item.postId) ? 'Bỏ yêu thích' : 'Thêm vào yêu thích'}
                        className={`flex-1 px-5 py-2.5 text-xs font-bold rounded-full transition-all cursor-pointer text-center border ${
                          isFavorite(item.postId)
                            ? 'bg-rose-50 border-rose-300 text-rose-600 hover:bg-rose-100'
                            : 'bg-white border-surface-300 text-surface-600 hover:bg-rose-50 hover:border-rose-300 hover:text-rose-500'
                        }`}
                      >
                        {isFavorite(item.postId) ? '❤️ Yêu thích' : '♡ Yêu thích'}
                      </button>
                    </div>
                  </div>
                )
              })}

              {/* ── Pagination Buttons ── */}
              {totalPages > 1 && (
                <div className="flex justify-center items-center gap-2 mt-8 pt-4">
                  <button
                    onClick={() => setPage(p => Math.max(1, p - 1))}
                    disabled={page === 1}
                    className="px-4 py-2 bg-white border border-surface-200 rounded-xl text-xs font-bold hover:bg-surface-50 disabled:opacity-50 disabled:hover:bg-white transition-all cursor-pointer"
                  >
                    ← Trước
                  </button>
                  {Array.from({ length: totalPages }, (_, i) => i + 1).map((n) => (
                    <button
                      key={n}
                      onClick={() => setPage(n)}
                      className={`w-9 h-9 rounded-xl text-xs font-bold transition-all cursor-pointer ${
                        n === page
                          ? 'bg-primary-600 text-white shadow-sm'
                          : 'bg-white border border-surface-200 hover:bg-surface-50'
                      }`}
                    >
                      {n}
                    </button>
                  ))}
                  <button
                    onClick={() => setPage(p => Math.min(totalPages, p + 1))}
                    disabled={page === totalPages}
                    className="px-4 py-2 bg-white border border-surface-200 rounded-xl text-xs font-bold hover:bg-surface-50 disabled:opacity-50 disabled:hover:bg-white transition-all cursor-pointer"
                  >
                    Sau →
                  </button>
                </div>
              )}
            </div>
          )}
        </section>
      </div>

      {/* ── Footer ── */}
      <Footer />

      {/* ── Guest Auth Modal Interceptor ── */}
      {isAuthModalOpen && (
        <AuthModal
          isOpen={isAuthModalOpen}
          onClose={() => {
            setIsAuthModalOpen(false)
            setPendingPostForChat(null)
          }}
          onSuccess={(loggedInUser) => {
            setIsAuthModalOpen(false)
            if (pendingPostForChat) {
              handleContact(pendingPostForChat, loggedInUser)
              setPendingPostForChat(null)
            }
          }}
        />
      )}
    </div>
  )
}

// ===================== FOOTER COMPONENT =====================
function Footer() {
  return (
    <footer className="border-t border-surface-200 bg-white mt-20 py-8">
      <div className="max-w-7xl mx-auto px-4 flex flex-col sm:flex-row justify-between items-center gap-4 text-center sm:text-left">
        <div>
          <h3 className="text-lg font-bold text-primary-600 tracking-wide">RENT+</h3>
          <p className="text-xs text-surface-400 mt-1">Nền tảng tìm kiếm và quản lý phòng trọ trực tuyến</p>
        </div>
        <div className="text-xs text-surface-400 font-medium">
          © 2026 RENT+. Bảo lưu mọi quyền.
        </div>
      </div>
    </footer>
  )
}
