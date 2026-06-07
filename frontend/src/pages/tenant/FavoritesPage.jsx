import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Heart, Trash2, CheckSquare, Square, X, MapPin, BedDouble, MessageCircle } from 'lucide-react'
import { useFavorites } from '../../context/FavoritesContext'
import { useAuth } from '../../context/AuthContext'
import { getAssetUrl } from '../../api/axiosInstance'
import { formatCurrency } from '../../utils/formatCurrency'

export default function FavoritesPage() {
  const navigate = useNavigate()
  const { user } = useAuth()
  const { favorites, removeFavorite, removeFavorites, clearAll, maxFavorites } = useFavorites()

  const [selectMode, setSelectMode] = useState(false)
  const [selectedIds, setSelectedIds] = useState(new Set())
  const [confirmClear, setConfirmClear] = useState(false)

  const toggleSelect = (postId) => {
    setSelectedIds((prev) => {
      const next = new Set(prev)
      next.has(postId) ? next.delete(postId) : next.add(postId)
      return next
    })
  }

  const toggleAll = () => {
    if (selectedIds.size === favorites.length) {
      setSelectedIds(new Set())
    } else {
      setSelectedIds(new Set(favorites.map((f) => f.postId)))
    }
  }

  const handleDeleteSelected = () => {
    removeFavorites([...selectedIds])
    setSelectedIds(new Set())
    if (favorites.length - selectedIds.size === 0) setSelectMode(false)
  }

  const handleExitSelectMode = () => {
    setSelectMode(false)
    setSelectedIds(new Set())
  }

  const fillPercent = Math.round((favorites.length / maxFavorites) * 100)
  const isNearLimit = favorites.length >= maxFavorites - 2

  return (
    <div className="animate-fade-in max-w-4xl mx-auto px-4 py-6">
      {/* Header */}
      <div className="flex items-start justify-between gap-4 mb-6">
        <div>
          <h1 className="text-2xl font-bold text-surface-950 flex items-center gap-2.5">
            <span className="p-2 bg-rose-50 text-rose-500 rounded-xl">
              <Heart size={22} className="fill-rose-400 text-rose-500" />
            </span>
            Danh sách Yêu thích
          </h1>
          <p className="text-sm text-surface-500 mt-1.5 ml-11">
            Các bài đăng bạn đã lưu để xem lại sau
          </p>
        </div>

        {/* Quota Badge */}
        <div className="flex flex-col items-end gap-1.5 shrink-0">
          <div className={`flex items-center gap-1.5 text-xs font-bold px-3 py-1.5 rounded-full ${
            favorites.length >= maxFavorites
              ? 'bg-rose-100 text-rose-600'
              : isNearLimit
              ? 'bg-warning-50 text-warning-600'
              : 'bg-surface-100 text-surface-600'
          }`}>
            <Heart size={12} className={favorites.length >= maxFavorites ? 'fill-rose-500' : ''} />
            {favorites.length} / {maxFavorites}
          </div>
          {/* Progress bar */}
          <div className="w-28 h-1.5 bg-surface-100 rounded-full overflow-hidden">
            <div
              className={`h-full rounded-full transition-all duration-500 ${
                favorites.length >= maxFavorites
                  ? 'bg-rose-500'
                  : isNearLimit
                  ? 'bg-warning-500'
                  : 'bg-primary-500'
              }`}
              style={{ width: `${fillPercent}%` }}
            />
          </div>
        </div>
      </div>

      {/* Limit warning */}
      {favorites.length >= maxFavorites && (
        <div className="mb-4 flex items-center gap-3 p-3.5 bg-rose-50 border border-rose-200 rounded-2xl text-rose-700 text-xs font-medium">
          <Heart size={16} className="shrink-0 fill-rose-400" />
          Bạn đã đạt giới hạn {maxFavorites} phòng yêu thích. Hãy xóa bớt để thêm phòng mới.
        </div>
      )}

      {/* Toolbar */}
      {favorites.length > 0 && (
        <div className="flex items-center justify-between mb-5 gap-3 flex-wrap">
          {selectMode ? (
            <>
              <div className="flex items-center gap-2">
                <button
                  onClick={toggleAll}
                  className="flex items-center gap-1.5 text-xs font-semibold text-surface-600 hover:text-surface-900 transition-colors cursor-pointer"
                >
                  {selectedIds.size === favorites.length ? (
                    <CheckSquare size={16} className="text-primary-600" />
                  ) : (
                    <Square size={16} />
                  )}
                  {selectedIds.size === favorites.length ? 'Bỏ chọn tất cả' : 'Chọn tất cả'}
                </button>
                <span className="text-surface-300">|</span>
                <span className="text-xs text-surface-500">Đã chọn {selectedIds.size} mục</span>
              </div>

              <div className="flex items-center gap-2">
                {selectedIds.size > 0 && (
                  <button
                    onClick={handleDeleteSelected}
                    className="flex items-center gap-1.5 px-4 py-2 bg-rose-600 hover:bg-rose-700 text-white text-xs font-bold rounded-xl transition-all cursor-pointer shadow-sm"
                  >
                    <Trash2 size={14} />
                    Xóa {selectedIds.size} mục
                  </button>
                )}
                <button
                  onClick={handleExitSelectMode}
                  className="flex items-center gap-1.5 px-4 py-2 bg-surface-100 hover:bg-surface-200 text-surface-700 text-xs font-bold rounded-xl transition-all cursor-pointer"
                >
                  <X size={14} />
                  Hủy
                </button>
              </div>
            </>
          ) : (
            <>
              <button
                onClick={() => setSelectMode(true)}
                className="flex items-center gap-1.5 px-4 py-2 bg-surface-100 hover:bg-surface-200 text-surface-700 text-xs font-bold rounded-xl transition-all cursor-pointer"
              >
                <CheckSquare size={14} />
                Chọn nhiều
              </button>
              <button
                onClick={() => setConfirmClear(true)}
                className="flex items-center gap-1.5 px-4 py-2 bg-rose-50 hover:bg-rose-100 text-rose-600 text-xs font-bold rounded-xl transition-all cursor-pointer"
              >
                <Trash2 size={14} />
                Xóa tất cả
              </button>
            </>
          )}
        </div>
      )}

      {/* Confirm Clear All Dialog */}
      {confirmClear && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/40 backdrop-blur-sm">
          <div className="bg-white rounded-3xl p-6 shadow-2xl max-w-sm w-full animate-fade-in">
            <div className="flex justify-center mb-4">
              <span className="p-4 bg-rose-50 rounded-2xl">
                <Trash2 size={28} className="text-rose-500" />
              </span>
            </div>
            <h3 className="text-base font-bold text-surface-900 text-center mb-1">Xóa toàn bộ yêu thích?</h3>
            <p className="text-xs text-surface-500 text-center mb-6">
              Thao tác này sẽ xóa tất cả {favorites.length} phòng trong danh sách yêu thích. Không thể hoàn tác.
            </p>
            <div className="flex gap-3">
              <button
                onClick={() => setConfirmClear(false)}
                className="flex-1 py-2.5 bg-surface-100 hover:bg-surface-200 text-surface-700 font-semibold rounded-xl text-sm transition-all cursor-pointer"
              >
                Hủy
              </button>
              <button
                onClick={() => { clearAll(); setConfirmClear(false); setSelectMode(false); setSelectedIds(new Set()) }}
                className="flex-1 py-2.5 bg-rose-600 hover:bg-rose-700 text-white font-semibold rounded-xl text-sm transition-all cursor-pointer shadow-sm"
              >
                Xóa tất cả
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Empty State */}
      {favorites.length === 0 ? (
        <div className="flex flex-col items-center justify-center py-24 text-center">
          <div className="p-6 bg-rose-50 rounded-full mb-5">
            <Heart size={44} className="text-rose-300" />
          </div>
          <h3 className="text-lg font-bold text-surface-800 mb-2">Chưa có phòng yêu thích</h3>
          <p className="text-sm text-surface-500 max-w-xs leading-relaxed mb-6">
            Nhấn vào biểu tượng ❤️ trên bài đăng để lưu phòng vào danh sách yêu thích của bạn.
          </p>
          <button
            onClick={() => navigate('/tenant')}
            className="px-6 py-2.5 bg-primary-600 hover:bg-primary-700 text-white font-semibold rounded-xl text-sm transition-all cursor-pointer shadow-sm"
          >
            Tìm phòng ngay
          </button>
        </div>
      ) : (
        <div className="space-y-3">
          {favorites.map((item) => {
            const room = item.room
            const coverImage = item.images?.length > 0
              ? getAssetUrl(item.images.sort((a, b) => (a.sortOrder ?? 0) - (b.sortOrder ?? 0))[0]?.postImageUrl)
              : null
            const isSelected = selectedIds.has(item.postId)

            return (
              <div
                key={item.postId}
                onClick={selectMode ? () => toggleSelect(item.postId) : undefined}
                className={`group bg-white rounded-2xl border overflow-hidden transition-all flex gap-4 p-4 shadow-sm cursor-pointer ${
                  selectMode
                    ? isSelected
                      ? 'border-primary-400 bg-primary-50/40 shadow-md'
                      : 'border-surface-200 hover:border-surface-300'
                    : 'border-surface-200 hover:shadow-md hover:border-primary-200'
                }`}
              >
                {/* Checkbox (select mode) */}
                {selectMode && (
                  <div className="flex items-center shrink-0">
                    {isSelected ? (
                      <CheckSquare size={20} className="text-primary-600" />
                    ) : (
                      <Square size={20} className="text-surface-400" />
                    )}
                  </div>
                )}

                {/* Cover Image */}
                {coverImage ? (
                  <img
                    src={coverImage}
                    alt={item.title}
                    className="w-28 h-24 object-cover rounded-xl shrink-0"
                  />
                ) : (
                  <div className="w-28 h-24 bg-surface-100 rounded-xl flex items-center justify-center shrink-0">
                    <span className="text-2xl">🏠</span>
                  </div>
                )}

                {/* Info */}
                <div className="flex-1 min-w-0 flex flex-col justify-between py-0.5">
                  <div>
                    <h3 className="font-bold text-surface-900 text-sm leading-snug line-clamp-2 mb-1">
                      {item.title}
                    </h3>
                    {item.property && (
                      <p className="flex items-center gap-1 text-xs text-surface-500 mb-2">
                        <MapPin size={11} className="shrink-0" />
                        {[item.property.ward, item.property.district, item.property.city]
                          .filter(Boolean).join(', ')}
                      </p>
                    )}
                    <div className="flex items-center gap-2 flex-wrap">
                      {room?.bedrooms && (
                        <span className="flex items-center gap-1 text-[11px] text-surface-600 bg-surface-50 border border-surface-200 px-2 py-0.5 rounded-lg">
                          <BedDouble size={11} />
                          {room.bedrooms} phòng ngủ
                        </span>
                      )}
                      {room?.amenities?.slice(0, 2).map((a) => (
                        <span key={a.amenityId} className="text-[11px] text-surface-600 bg-surface-50 border border-surface-200 px-2 py-0.5 rounded-lg">
                          {a.name}
                        </span>
                      ))}
                    </div>
                  </div>
                  <div className="flex items-center justify-between mt-2">
                    <span className="text-sm font-bold text-primary-600">
                      {formatCurrency(room?.basePrice)}
                      <span className="text-xs font-normal text-surface-400">/tháng</span>
                    </span>
                  </div>
                </div>

                {/* Action Buttons (hidden in select mode) */}
                {!selectMode && (
                  <div className="flex flex-col gap-2 shrink-0 justify-center">
                    <button
                      onClick={(e) => { e.stopPropagation(); navigate(`/tenant/posts/${item.postId}`) }}
                      className="px-4 py-2 bg-primary-600 hover:bg-primary-700 text-white text-xs font-bold rounded-xl transition-all cursor-pointer whitespace-nowrap shadow-sm"
                    >
                      Chi tiết
                    </button>
                    <button
                      onClick={(e) => { e.stopPropagation(); removeFavorite(item.postId) }}
                      className="px-4 py-2 bg-rose-50 hover:bg-rose-100 text-rose-600 text-xs font-bold rounded-xl transition-all cursor-pointer whitespace-nowrap border border-rose-200"
                    >
                      Bỏ lưu
                    </button>
                  </div>
                )}
              </div>
            )
          })}
        </div>
      )}
    </div>
  )
}
