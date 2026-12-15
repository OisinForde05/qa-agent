import { useState } from 'react'

function useStoredInput(key: string) {
  const [value, setValue] = useState(() => {
    try {
      return localStorage.getItem(key) ?? ''
    } catch {
      return ''
    }
  })

  function updateValue(newValue: string) {
    setValue(newValue)

    try {
      if (newValue === '') {
        localStorage.removeItem(key)
      } else {
        localStorage.setItem(key, newValue)
      }
    } catch {
      // Keep the form usable if browser storage is unavailable.
    }
  }

  return [value, updateValue] as const
}

export default useStoredInput