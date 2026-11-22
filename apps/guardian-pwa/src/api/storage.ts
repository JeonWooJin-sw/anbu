// 브라우저에 값 하나를 저장·조회·삭제한다.
// 사생활 보호 모드 등에서 localStorage가 막혀 있어도 앱이 멈추지 않게 오류는 삼킨다.
export function storedValue(key: string) {
  return {
    get(): string | null {
      try {
        return localStorage.getItem(key);
      } catch {
        return null;
      }
    },
    set(value: string): void {
      try {
        localStorage.setItem(key, value);
      } catch {
        // 저장 실패: 이번 화면에서는 동작하지만 새로고침하면 다시 로그인해야 한다
      }
    },
    clear(): void {
      try {
        localStorage.removeItem(key);
      } catch {
        // 무시
      }
    },
  };
}
