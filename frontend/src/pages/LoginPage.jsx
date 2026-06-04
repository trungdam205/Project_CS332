import { useState } from 'react'
import { useNavigate, useLocation } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

export default function LoginPage() {
  const navigate = useNavigate()
  const location = useLocation()
  const { login, register } = useAuth()

  // State
  const [isLogin, setIsLogin] = useState(location.state?.register ? false : true)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [hoveredRole, setHoveredRole] = useState(null)

  // Form State
  const [form, setForm] = useState({
    email: '',
    password: '',
    fullName: '',
    phone: '',
    role: 'tenant', // Default to tenant
  })
  const [confirmPassword, setConfirmPassword] = useState('')

  const handleChange = (e) => {
    setForm({ ...form, [e.target.name]: e.target.value })
    setError('')
    setSuccess('')
  }

  const handleRoleChange = (selectedRole) => {
    setForm(prev => ({ ...prev, role: selectedRole }))
    setError('')
    setSuccess('')
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setLoading(true)
    setError('')
    setSuccess('')

    if (!isLogin && form.password !== confirmPassword) {
      setError('Mật khẩu xác nhận không khớp!')
      setLoading(false)
      return
    }

    try {
      if (isLogin) {
        // Log in
        const user = await login(form.email, form.password)
        const role = user?.role?.toLowerCase()
        // Check if there is a redirection in navigation state (from details page)
        if (location.state?.redirectTo) {
          navigate(location.state.redirectTo)
        } else {
          navigate(role === 'owner' ? '/owner/dashboard' : '/tenant')
        }
      } else {
        // Register
        await register(form)
        setSuccess('Đăng ký thành công! Vui lòng đăng nhập.')
        setIsLogin(true)
        setForm({ ...form, password: '', fullName: '', phone: '' })
        setConfirmPassword('')
      }
    } catch (err) {
      const msg =
        err.response?.data?.message ||
        err.response?.data?.data ||
        'Đã xảy ra lỗi. Vui lòng thử lại.'
      setError(msg)
    } finally {
      setLoading(false)
    }
  }

  // Active role is either the hovered role (for instant feedback) or the actual form role
  const activeRole = hoveredRole || form.role
  const isHoveringInactive = hoveredRole && hoveredRole !== form.role
  const opacity = isHoveringInactive ? 0.85 : 1
  const scale = isHoveringInactive ? 0.98 : 1

  return (
    <>
      <style>{`
        .login-container {
          width: 100vw;
          min-height: 100vh;
          display: flex;
          flex-direction: row;
          background: white;
          overflow-x: hidden;
          box-sizing: border-box;
          font-family: 'Inter', sans-serif;
        }
        .login-left {
          width: 65%;
          min-height: 100vh;
          position: relative;
          display: flex;
          flex-direction: column;
          justify-content: center;
          align-items: center;
          padding: 40px;
          box-sizing: border-box;
          background: white;
        }
        .login-right {
          width: 35%;
          background: #AD4B4B;
          min-height: 100vh;
          position: relative;
          box-sizing: border-box;
        }
        .logo-container {
          position: absolute;
          left: 40px;
          top: 40px;
          cursor: pointer;
          user-select: none;
        }
        .role-container {
          position: absolute;
          left: 0;
          top: 50%;
          transform: translateY(-50%);
          width: 250px;
          height: 180px;
          z-index: 10;
        }
        
        @media (max-width: 900px) {
          .login-container {
            flex-direction: column;
          }
          .login-left {
            width: 100%;
            min-height: auto;
            padding: 100px 20px 40px;
          }
          .login-right {
            width: 100%;
            min-height: 200px;
            display: flex;
            justify-content: center;
            align-items: center;
          }
          .logo-container {
            position: relative;
            left: 0;
            top: 0;
            margin-bottom: 40px;
            text-align: center;
          }
          .role-container {
            position: relative;
            left: 0;
            top: 0;
            transform: none;
            width: 100%;
            height: 70px;
            display: flex;
            justify-content: center;
            gap: 20px;
          }
          .role-selector-bg {
            display: none; /* Hide sliding block on mobile, fallback to simple pill styles */
          }
          .role-button {
            position: static !important;
            width: 140px !important;
            height: 44px !important;
            border-radius: 22px !important;
            padding-left: 0 !important;
            justify-content: center !important;
            transition: all 0.2s ease !important;
          }
          .role-button.active {
            background: white !important;
            color: #AD4B4B !important;
            box-shadow: 0 4px 10px rgba(0, 0, 0, 0.1) !important;
          }
          .role-button.inactive {
            background: rgba(255, 255, 255, 0.1) !important;
            color: white !important;
          }
        }
        /* WebKit Autofill custom overrides */
        input:-webkit-autofill,
        input:-webkit-autofill:hover, 
        input:-webkit-autofill:focus, 
        input:-webkit-autofill:active {
          -webkit-box-shadow: 0 0 0 1000px white inset !important;
          -webkit-text-fill-color: #333 !important;
          transition: background-color 5000s ease-in-out 0s;
        }
      `}</style>

      <div className="login-container">
        {/* Left Side Section (65% width fluid) */}
        <div className="login-left">
          {/* Logo */}
          <div className="logo-container" onClick={() => navigate('/')}>
            <span style={{color: 'black', fontSize: 50, fontFamily: 'Inter', fontWeight: '700', wordWrap: 'break-word'}}>RENT</span>
            <span style={{color: '#E4D01E', fontSize: 50, fontFamily: 'Inter', fontWeight: '700', wordWrap: 'break-word'}}>+</span>
          </div>

          {/* Form & Tabs Centered container */}
          <div style={{
            width: 528,
            height: isLogin ? 356 : 473,
            position: 'relative',
            transition: 'height 0.3s ease'
          }}>
            {/* ĐĂNG NHẬP Tab Button */}
            <div 
              onClick={() => {
                setIsLogin(true)
                setError('')
                setSuccess('')
              }}
              style={{
                width: 182, 
                left: 74, 
                top: 0, 
                height: 91,
                position: 'absolute', 
                cursor: 'pointer',
                userSelect: 'none',
                zIndex: 3
              }}
            >
              <div style={{
                alignSelf: 'stretch', 
                height: 60, 
                textAlign: 'center', 
                justifyContent: 'flex-end', 
                display: 'flex', 
                flexDirection: 'column', 
                color: isLogin ? '#AD4B4B' : 'rgba(130, 130, 130, 0.63)', 
                fontSize: 30, 
                fontFamily: 'Inter', 
                fontWeight: isLogin ? '700' : '400', 
                whiteSpace: 'nowrap',
                transition: 'color 0.3s ease'
              }}>
                ĐĂNG NHẬP
              </div>
            </div>

            {/* ĐĂNG KÝ Tab Button */}
            <div 
              onClick={() => {
                setIsLogin(false)
                setError('')
                setSuccess('')
              }}
              style={{
                width: 182, 
                left: 311, 
                top: 0, 
                height: 91,
                position: 'absolute', 
                cursor: 'pointer',
                userSelect: 'none',
                zIndex: 3
              }}
            >
              <div style={{
                alignSelf: 'stretch', 
                height: 60, 
                textAlign: 'center', 
                justifyContent: 'flex-end', 
                display: 'flex', 
                flexDirection: 'column', 
                color: !isLogin ? '#AD4B4B' : 'rgba(130, 130, 130, 0.63)', 
                fontSize: 30, 
                fontFamily: 'Inter', 
                fontWeight: !isLogin ? '700' : '400', 
                whiteSpace: 'nowrap',
                transition: 'color 0.3s ease'
              }}>
                ĐĂNG KÝ
              </div>
            </div>

            {/* Static Inactive Underline 1 (left) */}
            <div style={{
              width: 131,
              height: 1,
              background: 'rgba(130, 130, 130, 0.63)',
              position: 'absolute',
              left: 99.5,
              top: 91,
              zIndex: 1
            }} />

            {/* Static Inactive Underline 2 (right) */}
            <div style={{
              width: 131,
              height: 1,
              background: 'rgba(130, 130, 130, 0.63)',
              position: 'absolute',
              left: 336.5,
              top: 91,
              zIndex: 1
            }} />

            {/* Sliding Active Red Underline */}
            <div style={{
              width: 131,
              height: 2,
              background: '#AD4B4B',
              position: 'absolute',
              left: 0,
              top: 90.5,
              transform: `translateX(${isLogin ? '99.5px' : '336.5px'})`,
              transition: 'transform 0.3s cubic-bezier(0.25, 1, 0.5, 1)',
              zIndex: 2
            }} />

            {/* Error / Success message banner */}
            {error && (
              <div style={{
                position: 'absolute',
                left: 0,
                top: 115,
                width: 528,
                padding: '10px 16px',
                background: '#FEE2E2',
                border: '1.5px solid #FCA5A5',
                color: '#DC2626',
                borderRadius: '12px',
                fontSize: '14px',
                fontWeight: '600',
                fontFamily: 'Inter',
                boxSizing: 'border-box',
                zIndex: 10
              }}>
                {error}
              </div>
            )}
            {success && (
              <div style={{
                position: 'absolute',
                left: 0,
                top: 115,
                width: 528,
                padding: '10px 16px',
                background: '#ECFDF5',
                border: '1.5px solid #A7F3D0',
                color: '#059669',
                borderRadius: '12px',
                fontSize: '14px',
                fontWeight: '600',
                fontFamily: 'Inter',
                boxSizing: 'border-box',
                zIndex: 10
              }}>
                {success}
              </div>
            )}

            {/* Form Fields Panel */}
            <form onSubmit={handleSubmit} style={{
              width: 528, 
              height: isLogin ? 180 : 297, 
              left: 0, 
              top: 176, 
              position: 'absolute',
              transition: 'height 0.3s ease'
            }}>
              {isLogin ? (
                /* ===== LOGIN FIELDS ===== */
                <>
                  {/* Email / SĐT Input (top: 0) */}
                  <div style={{
                    width: 528, 
                    height: 39.50, 
                    left: 0, 
                    top: 0, 
                    position: 'absolute', 
                    background: 'white', 
                    boxShadow: '0 2px 8px rgba(0, 0, 0, 0.08)', 
                    borderRadius: 40, 
                    outline: '1px #AD4B4B solid', 
                    outlineOffset: '-1px', 
                    justifyContent: 'flex-start', 
                    alignItems: 'center', 
                    display: 'inline-flex',
                    boxSizing: 'border-box',
                    overflow: 'hidden'
                  }}>
                    <input
                      type="text"
                      name="email"
                      placeholder="Email hoặc số điện thoại"
                      value={form.email}
                      onChange={handleChange}
                      required
                      style={{
                        width: '100%',
                        height: '100%',
                        border: 'none',
                        outline: 'none',
                        background: 'transparent',
                        color: '#333',
                        fontSize: 15,
                        fontFamily: 'Inter',
                        fontWeight: '400',
                        padding: '0 20px',
                        boxSizing: 'border-box',
                        borderRadius: 'inherit'
                      }}
                    />
                  </div>

                  {/* Password Input (top: 51.50) */}
                  <div style={{
                    width: 528, 
                    height: 39.50, 
                    left: 0, 
                    top: 51.50, 
                    position: 'absolute', 
                    background: 'white', 
                    boxShadow: '0 2px 8px rgba(0, 0, 0, 0.08)', 
                    borderRadius: 40, 
                    outline: '1px #AD4B4B solid', 
                    outlineOffset: '-1px', 
                    justifyContent: 'flex-start', 
                    alignItems: 'center', 
                    display: 'inline-flex',
                    boxSizing: 'border-box',
                    overflow: 'hidden'
                  }}>
                    <input
                      type="password"
                      name="password"
                      placeholder="Mật khẩu"
                      value={form.password}
                      onChange={handleChange}
                      required
                      style={{
                        width: '100%',
                        height: '100%',
                        border: 'none',
                        outline: 'none',
                        background: 'transparent',
                        color: '#333',
                        fontSize: 15,
                        fontFamily: 'Inter',
                        fontWeight: '400',
                        padding: '0 20px',
                        boxSizing: 'border-box',
                        borderRadius: 'inherit'
                      }}
                    />
                  </div>

                  {/* Quên mật khẩu? (top: 118.50) */}
                  <button
                    type="button"
                    onClick={() => alert("Chức năng quên mật khẩu tạm thời chưa hỗ trợ.")}
                    style={{
                      width: 176.50, 
                      height: 39.50, 
                      left: -19, 
                      top: 118.50, 
                      position: 'absolute', 
                      textAlign: 'center', 
                      justifyContent: 'flex-end', 
                      display: 'flex', 
                      flexDirection: 'column', 
                      color: '#AD4B4B', 
                      fontSize: 15, 
                      fontFamily: 'Inter', 
                      fontWeight: '700',
                      background: 'none',
                      border: 'none',
                      outline: 'none',
                      cursor: 'pointer',
                      padding: 0
                    }}
                  >
                    Quên mật khẩu?
                  </button>

                  {/* Submit Button (top: 129.50) */}
                  <button
                    type="submit"
                    disabled={loading}
                    style={{
                      width: 176.50, 
                      height: 39.50, 
                      left: 315.50, 
                      top: 129.50, 
                      position: 'absolute', 
                      background: '#AD4B4B', 
                      borderRadius: 10, 
                      justifyContent: 'center', 
                      alignItems: 'center', 
                      display: 'inline-flex',
                      border: 'none',
                      outline: 'none',
                      cursor: 'pointer',
                      color: 'white',
                      fontSize: 15,
                      fontFamily: 'Inter',
                      fontWeight: '700',
                      transition: 'opacity 0.2s ease'
                    }}
                  >
                    {loading ? 'Đang xử lý...' : 'Đăng nhập'}
                  </button>
                </>
              ) : (
                /* ===== REGISTER FIELDS ===== */
                <>
                  {/* Email (top: 0) */}
                  <div style={{
                    width: 528, 
                    height: 39.50, 
                    left: 0, 
                    top: 0, 
                    position: 'absolute', 
                    background: 'white', 
                    boxShadow: '0 2px 8px rgba(0, 0, 0, 0.08)', 
                    borderRadius: 40, 
                    outline: '1px #AD4B4B solid', 
                    outlineOffset: '-1px', 
                    justifyContent: 'flex-start', 
                    alignItems: 'center', 
                    display: 'inline-flex',
                    boxSizing: 'border-box',
                    overflow: 'hidden'
                  }}>
                    <input
                      type="email"
                      name="email"
                      placeholder="Email"
                      value={form.email}
                      onChange={handleChange}
                      required
                      style={{
                        width: '100%',
                        height: '100%',
                        border: 'none',
                        outline: 'none',
                        background: 'transparent',
                        color: '#333',
                        fontSize: 15,
                        fontFamily: 'Inter',
                        fontWeight: '400',
                        padding: '0 20px',
                        boxSizing: 'border-box',
                        borderRadius: 'inherit'
                      }}
                    />
                  </div>

                  {/* Phone (top: 51.50) */}
                  <div style={{
                    width: 528, 
                    height: 39.50, 
                    left: 0, 
                    top: 51.50, 
                    position: 'absolute', 
                    background: 'white', 
                    boxShadow: '0 2px 8px rgba(0, 0, 0, 0.08)', 
                    borderRadius: 40, 
                    outline: '1px #AD4B4B solid', 
                    outlineOffset: '-1px', 
                    justifyContent: 'flex-start', 
                    alignItems: 'center', 
                    display: 'inline-flex',
                    boxSizing: 'border-box',
                    overflow: 'hidden'
                  }}>
                    <input
                      type="tel"
                      name="phone"
                      placeholder="Số điện thoại"
                      value={form.phone}
                      onChange={handleChange}
                      required
                      style={{
                        width: '100%',
                        height: '100%',
                        border: 'none',
                        outline: 'none',
                        background: 'transparent',
                        color: '#333',
                        fontSize: 15,
                        fontFamily: 'Inter',
                        fontWeight: '400',
                        padding: '0 20px',
                        boxSizing: 'border-box',
                        borderRadius: 'inherit'
                      }}
                    />
                  </div>

                  {/* Username (top: 103) */}
                  <div style={{
                    width: 528, 
                    height: 39.50, 
                    left: 0, 
                    top: 103, 
                    position: 'absolute', 
                    background: 'white', 
                    boxShadow: '0 2px 8px rgba(0, 0, 0, 0.08)', 
                    borderRadius: 40, 
                    outline: '1px #AD4B4B solid', 
                    outlineOffset: '-1px', 
                    justifyContent: 'flex-start', 
                    alignItems: 'center', 
                    display: 'inline-flex',
                    boxSizing: 'border-box',
                    overflow: 'hidden'
                  }}>
                    <input
                      type="text"
                      name="fullName"
                      placeholder="Tên người dùng"
                      value={form.fullName}
                      onChange={handleChange}
                      required
                      style={{
                        width: '100%',
                        height: '100%',
                        border: 'none',
                        outline: 'none',
                        background: 'transparent',
                        color: '#333',
                        fontSize: 15,
                        fontFamily: 'Inter',
                        fontWeight: '400',
                        padding: '0 20px',
                        boxSizing: 'border-box',
                        borderRadius: 'inherit'
                      }}
                    />
                  </div>

                  {/* Password (top: 154.50) */}
                  <div style={{
                    width: 528, 
                    height: 39.50, 
                    left: 0, 
                    top: 154.50, 
                    position: 'absolute', 
                    background: 'white', 
                    boxShadow: '0 2px 8px rgba(0, 0, 0, 0.08)', 
                    borderRadius: 40, 
                    outline: '1px #AD4B4B solid', 
                    outlineOffset: '-1px', 
                    justifyContent: 'flex-start', 
                    alignItems: 'center', 
                    display: 'inline-flex',
                    boxSizing: 'border-box',
                    overflow: 'hidden'
                  }}>
                    <input
                      type="password"
                      name="password"
                      placeholder="Mật khẩu"
                      value={form.password}
                      onChange={handleChange}
                      required
                      style={{
                        width: '100%',
                        height: '100%',
                        border: 'none',
                        outline: 'none',
                        background: 'transparent',
                        color: '#333',
                        fontSize: 15,
                        fontFamily: 'Inter',
                        fontWeight: '400',
                        padding: '0 20px',
                        boxSizing: 'border-box',
                        borderRadius: 'inherit'
                      }}
                    />
                  </div>

                  {/* Confirm Password (top: 206) */}
                  <div style={{
                    width: 528, 
                    height: 39.50, 
                    left: 0, 
                    top: 206, 
                    position: 'absolute', 
                    background: 'white', 
                    boxShadow: '0 2px 8px rgba(0, 0, 0, 0.08)', 
                    borderRadius: 40, 
                    outline: '1px #AD4B4B solid', 
                    outlineOffset: '-1px', 
                    justifyContent: 'flex-start', 
                    alignItems: 'center', 
                    display: 'inline-flex',
                    boxSizing: 'border-box',
                    overflow: 'hidden'
                  }}>
                    <input
                      type="password"
                      name="confirmPassword"
                      placeholder="Xác nhận mật khẩu"
                      value={confirmPassword}
                      onChange={(e) => setConfirmPassword(e.target.value)}
                      required
                      style={{
                        width: '100%',
                        height: '100%',
                        border: 'none',
                        outline: 'none',
                        background: 'transparent',
                        color: '#333',
                        fontSize: 15,
                        fontFamily: 'Inter',
                        fontWeight: '400',
                        padding: '0 20px',
                        boxSizing: 'border-box',
                        borderRadius: 'inherit'
                      }}
                    />
                  </div>

                  {/* Quên mật khẩu? (top: 272.50) */}
                  <button
                    type="button"
                    onClick={() => alert("Chức năng quên mật khẩu tạm thời chưa hỗ trợ.")}
                    style={{
                      width: 176.50, 
                      height: 39.50, 
                      left: -19, 
                      top: 272.50, 
                      position: 'absolute', 
                      textAlign: 'center', 
                      justifyContent: 'flex-end', 
                      display: 'flex', 
                      flexDirection: 'column', 
                      color: '#AD4B4B', 
                      fontSize: 15, 
                      fontFamily: 'Inter', 
                      fontWeight: '700',
                      background: 'none',
                      border: 'none',
                      outline: 'none',
                      cursor: 'pointer',
                      padding: 0
                    }}
                  >
                    Quên mật khẩu?
                  </button>

                  {/* Submit Button (top: 283.50) */}
                  <button
                    type="submit"
                    disabled={loading}
                    style={{
                      width: 176.50, 
                      height: 39.50, 
                      left: 315.50, 
                      top: 283.50, 
                      position: 'absolute', 
                      background: '#AD4B4B', 
                      borderRadius: 10, 
                      justifyContent: 'center', 
                      alignItems: 'center', 
                      display: 'inline-flex',
                      border: 'none',
                      outline: 'none',
                      cursor: 'pointer',
                      color: 'white',
                      fontSize: 15,
                      fontFamily: 'Inter',
                      fontWeight: '700',
                      transition: 'opacity 0.2s ease'
                    }}
                  >
                    {loading ? 'Đang xử lý...' : 'Đăng ký'}
                  </button>
                </>
              )}
            </form>
          </div>
        </div>

        {/* Right Side Section (35% width fluid) */}
        <div className="login-right">
          {/* Dynamic Jutting Role Selector Container */}
          <div className="role-container">
            
            {/* Sliding White Background Block */}
            <div 
              className="role-selector-bg"
              style={{
                position: 'absolute',
                left: -41, 
                width: 180, 
                height: 81, 
                background: 'white',
                borderRadius: '40.5px',
                transform: `translateY(${activeRole === 'tenant' ? '10px' : '83px'}) scale(${scale})`,
                opacity: opacity,
                transition: 'transform 0.3s cubic-bezier(0.25, 1, 0.5, 1), opacity 0.2s ease',
                pointerEvents: 'none',
                zIndex: 1
              }}
            >
              {/* Concave Top Corner Helper */}
              <div style={{
                position: 'absolute',
                left: 40,
                top: -30,
                width: 30,
                height: 30,
                overflow: 'hidden',
                pointerEvents: 'none'
              }}>
                <div style={{
                  position: 'absolute',
                  left: 0,
                  top: -30,
                  width: 60,
                  height: 60,
                  borderRadius: '50%',
                  background: 'transparent',
                  boxShadow: '0 0 0 30px white',
                  pointerEvents: 'none'
                }} />
              </div>
              {/* Concave Bottom Corner Helper */}
              <div style={{
                position: 'absolute',
                left: 40,
                top: 81,
                width: 30,
                height: 30,
                overflow: 'hidden',
                pointerEvents: 'none'
              }}>
                <div style={{
                  position: 'absolute',
                  left: 0,
                  top: 0,
                  width: 60,
                  height: 60,
                  borderRadius: '50%',
                  background: 'transparent',
                  boxShadow: '0 0 0 30px white',
                  pointerEvents: 'none'
                }} />
              </div>
            </div>

            {/* KHÁCH THUÊ Button */}
            <div 
              className={`role-button ${activeRole === 'tenant' ? 'active' : 'inactive'}`}
              onMouseEnter={() => setHoveredRole('tenant')}
              onMouseLeave={() => setHoveredRole(null)}
              onClick={() => handleRoleChange('tenant')}
              style={{
                position: 'absolute',
                left: -40, 
                top: 10, 
                width: 240, 
                height: 81, 
                display: 'flex',
                alignItems: 'center',
                paddingLeft: 50,
                color: activeRole === 'tenant' ? '#AD4B4B' : 'white', 
                fontSize: 15, 
                fontFamily: 'Inter', 
                fontWeight: '700', 
                cursor: 'pointer',
                userSelect: 'none',
                zIndex: 2,
                transition: 'color 0.3s ease'
              }}
            >
              KHÁCH THUÊ
            </div>

            {/* CHỦ TRỌ Button */}
            <div 
              className={`role-button ${activeRole === 'owner' ? 'active' : 'inactive'}`}
              onMouseEnter={() => setHoveredRole('owner')}
              onMouseLeave={() => setHoveredRole(null)}
              onClick={() => handleRoleChange('owner')}
              style={{
                position: 'absolute',
                left: -40, 
                top: 83, 
                width: 240, 
                height: 81, 
                display: 'flex',
                alignItems: 'center',
                paddingLeft: 50,
                color: activeRole === 'owner' ? '#AD4B4B' : 'white', 
                fontSize: 15, 
                fontFamily: 'Inter', 
                fontWeight: '700', 
                cursor: 'pointer',
                userSelect: 'none',
                zIndex: 2,
                transition: 'color 0.3s ease'
              }}
            >
              CHỦ TRỌ
            </div>

          </div>
        </div>
      </div>
    </>
  )
}


