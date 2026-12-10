import { useState } from 'react'
import type { FormEvent } from 'react'

function App() {
  const [email, setEmail] = useState('')
  const [message, setMessage] = useState('')
  const [isSending, setIsSending] = useState(false)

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

  return (
    <main>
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