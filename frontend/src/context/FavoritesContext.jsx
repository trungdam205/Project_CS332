import { createContext, useContext, useState, useEffect, useCallback } from 'react'
import { useAuth } from './AuthContext'

const FavoritesContext = createContext(null)

const MAX_FAVORITES = 15

export function FavoritesProvider({ children }) {
  const { user } = useAuth()
   const storageKey = `rentplus_favorites_${user?.userId || 'guest'}`

  const [favorites, setFavorites] = useState(() => {
    try {
      const stored = localStorage.getItem(storageKey)
      return stored ? JSON.parse(stored) : []
    } catch {
      return []
    }
  })

  // Re-load from localStorage when the logged-in user changes
  useEffect(() => {
    try {
      const stored = localStorage.getItem(storageKey)
      setFavorites(stored ? JSON.parse(stored) : [])
    } catch {
      setFavorites([])
    }
  }, [storageKey])

  // Persist to localStorage on every change
  useEffect(() => {
    try {
      localStorage.setItem(storageKey, JSON.stringify(favorites))
    } catch {
      // Quota exceeded or private browsing – fail silently
    }
  }, [favorites, storageKey])

  const isFavorite = useCallback(
    (postId) => favorites.some((f) => f.postId === postId),
    [favorites]
  )

  /**
   * Add a post to favorites.
   * @returns {true} on success, {false} when limit reached
   */
  const addFavorite = useCallback(
    (postItem) => {
      if (favorites.length >= MAX_FAVORITES) return false
      if (isFavorite(postItem.postId)) return true
      setFavorites((prev) => [...prev, postItem])
      return true
    },
    [favorites, isFavorite]
  )

  const removeFavorite = useCallback((postId) => {
    setFavorites((prev) => prev.filter((f) => f.postId !== postId))
  }, [])

  const removeFavorites = useCallback((postIds) => {
    setFavorites((prev) => prev.filter((f) => !postIds.includes(f.postId)))
  }, [])

  const clearAll = useCallback(() => setFavorites([]), [])

  return (
    <FavoritesContext.Provider
      value={{
        favorites,
        isFavorite,
        addFavorite,
        removeFavorite,
        removeFavorites,
        clearAll,
        maxFavorites: MAX_FAVORITES,
      }}
    >
      {children}
    </FavoritesContext.Provider>
  )
}

export function useFavorites() {
  const ctx = useContext(FavoritesContext)
  if (!ctx) throw new Error('useFavorites must be used inside FavoritesProvider')
  return ctx
}
