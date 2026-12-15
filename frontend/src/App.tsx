import { useState } from 'react'
import type { FormEvent } from 'react'

function App() {
  const [email, setEmail] = useState('')
  const [message, setMessage] = useState('')
  const [isSending, setIsSending] = useState(false)
  const [accessToken, setAccessToken] = useState('')
  const [authMessage, setAuthMessage] = useState('')
  const [isCheckingAuth, setIsCheckingAuth] = useState(false)
  const [isLoggingOut, setIsLoggingOut] = useState(false)

  async function handleSendCode(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setIsSending(true)
    setMessage('')

    try {
      const response = await fetch('/api/auth/email-verifications', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email: email.trim() }),
      })

      if (response.status === 429) {
        setMessage('잠시 후 인증 코드를 다시 요청해 주세요.')
        return
      }

      if (!response.ok) {
        setMessage('인증 코드를 보내지 못했어요. 이메일 주소를 확인해 주세요.')
        return
      }

      setMessage('인증 코드를 보냈어요. 받은편지함을 확인해 주세요.')
    } catch {
      setMessage('서버에 연결할 수 없어요.')
    } finally {
      setIsSending(false)
    }
  }

  async function handleSignUp(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    const form = new FormData(event.currentTarget)
    const signUpEmail = email.trim()

    if (!signUpEmail) {
      setMessage('먼저 이메일을 입력해 주세요.')
      return
    }

    setMessage('가입을 처리하고 있어요.')

    try {
      const response = await fetch('/api/sign-up', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          userId: String(form.get('userId') ?? ''),
          password: String(form.get('password') ?? ''),
          nickname: String(form.get('nickname') ?? ''),
          email: signUpEmail,
          verificationCode: String(form.get('verificationCode') ?? ''),
        }),
      })

      if (response.status === 201) {
        setMessage('회원가입이 완료됐어요.')
        return
      }

      setMessage('가입하지 못했어요. 가입 정보와 인증 코드를 확인해 주세요.')
    } catch {
      setMessage('서버에 연결할 수 없어요.')
    }
  }

  async function handleLogin(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const form = new FormData(event.currentTarget)

    setAuthMessage('로그인 중이에요.')

    try {
      const response = await fetch('/api/sign-in', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          userId: String(form.get('userId') ?? ''),
          password: String(form.get('password') ?? ''),
        }),
      })

      if (!response.ok) {
        setAuthMessage('로그인에 실패했어요.')
        return
      }

      const result: { data: { accessToken: string } } = await response.json()
      setAccessToken(result.data.accessToken)
      setAuthMessage('로그인했어요.')
    } catch {
      setAuthMessage('서버에 연결할 수 없어요.')
    }
  }

  async function refreshAccessToken(): Promise<string | null> {
    const csrfResponse = await fetch('/api/auth/csrf')
    if (!csrfResponse.ok) {
      return null
    }

    const csrf: { headerName: string; token: string } = await csrfResponse.json()
    const refreshResponse = await fetch('/api/auth/refresh', {
      method: 'POST',
      headers: { [csrf.headerName]: csrf.token },
    })

    if (!refreshResponse.ok) {
      return null
    }

    const result: { data: { accessToken: string } } = await refreshResponse.json()
    return result.data.accessToken
  }

  async function handleCheckAuth() {
    setIsCheckingAuth(true)

    try {
      let response = await fetch('/api/auth/me', {
        headers: { Authorization: `Bearer ${accessToken}` },
      })

      if (response.status === 401) {
        const newAccessToken = await refreshAccessToken()

        if (!newAccessToken) {
          setAccessToken('')
          setAuthMessage('인증을 갱신하지 못했어요. 다시 로그인해 주세요.')
          return
        }

        setAccessToken(newAccessToken)
        response = await fetch('/api/auth/me', {
          headers: { Authorization: `Bearer ${newAccessToken}` },
        })
      }

      if (!response.ok) {
        setAuthMessage(`인증 확인에 실패했어요. (${response.status})`)
        return
      }

      const result: { data: string } = await response.json()
      setAuthMessage(`인증 성공. 사용자 ID ${result.data}`)
    } catch {
      setAuthMessage('서버에 연결할 수 없어요.')
    } finally {
      setIsCheckingAuth(false)
    }
  }

  async function handleLogout() {
    setIsLoggingOut(true)
    setAuthMessage('로그아웃 중이에요.')

    try {
      const csrfResponse = await fetch('/api/auth/csrf')
      if (!csrfResponse.ok) {
        setAuthMessage('로그아웃 요청을 준비하지 못했어요.')
        return
      }

      const csrf: { headerName: string; token: string } = await csrfResponse.json()

      const response = await fetch('/api/auth/logout', {
        method: 'POST',
        headers: { [csrf.headerName]: csrf.token },
      })

      if (!response.ok) {
        setAuthMessage(`로그아웃에 실패했어요. (${response.status})`)
        return
      }

      setAccessToken('')
      setAuthMessage('로그아웃했어요.')
    } catch {
      setAuthMessage('서버에 연결할 수 없어요.')
    } finally {
      setIsLoggingOut(false)
    }
  }

  return (
    <main>
      <section>
        <h2>로그인</h2>

        <form onSubmit={handleLogin}>
          <label>
            아이디
            <input name="userId" autoComplete="username" required />
          </label>
          <label>
            비밀번호
            <input
              name="password"
              type="password"
              autoComplete="current-password"
              required
            />
          </label>
          <button type="submit">로그인</button>
        </form>

        <button type="button" onClick={handleCheckAuth} disabled={!accessToken || isCheckingAuth}>
          내 인증 확인
        </button>

        <button
          type="button"
          onClick={handleLogout}
          disabled={!accessToken || isCheckingAuth || isLoggingOut}
        >
          {isLoggingOut ? '로그아웃 중…' : '로그아웃'}
        </button>

        <p role="status">{authMessage}</p>
      </section>

      <h1>이메일 인증</h1>

      <form onSubmit={handleSendCode}>
        <label htmlFor="email">이메일</label>
        <input
          id="email"
          type="email"
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          required
        />

        <button type="submit" disabled={isSending}>
          {isSending ? '보내는 중…' : '인증 코드 보내기'}
        </button>
      </form>

      <form onSubmit={handleSignUp}>
        <label>
          인증 코드
          <input
            name="verificationCode"
            type="text"
            inputMode="numeric"
            pattern="[0-9]{6}"
            maxLength={6}
            required
          />
        </label>

        <label>
          아이디
          <input name="userId" required />
        </label>

        <label>
          비밀번호
          <input name="password" type="password" required />
        </label>

        <label>
          닉네임
          <input name="nickname" required />
        </label>

        <button type="submit">가입하기</button>
      </form>

      <p role="status">{message}</p>
    </main>
  )
}

export default App
