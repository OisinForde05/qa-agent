import { useEffect, useRef, useState } from 'react'
import type { FormEvent } from 'react'
import useStoredInput from './useStoredInput'

export type JiraRequirementPreview = {
  ticketKey: string
  title: string
  description: string
  acceptanceCriteria: string
}

function isObject(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null
}

function isJiraPreview(value: unknown): value is JiraRequirementPreview {
  return (
    isObject(value) &&
    typeof value.ticketKey === 'string' &&
    typeof value.title === 'string' &&
    typeof value.description === 'string' &&
    typeof value.acceptanceCriteria === 'string'
  )
}

type Props = {
  onUsePreview: (preview: JiraRequirementPreview) => void
  disabled: boolean
}

function JiraRequirementForm({ onUsePreview, disabled }: Props) {
  const [ticketKey, setTicketKey] = useStoredInput('qa-agent.jira.ticketKey')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [preview, setPreview] = useState<JiraRequirementPreview | null>(null)

  const activeRequest = useRef<AbortController | null>(null)

  useEffect(() => {
    return () => {
      activeRequest.current?.abort()
      activeRequest.current = null
    }
  }, [])

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    if (activeRequest.current) return

    const key = ticketKey.trim().toUpperCase()

    setError('')
    setPreview(null)

    if (!/^[A-Z][A-Z0-9_]*-[1-9][0-9]*$/.test(key)) {
      setError('Enter a valid Jira ticket key, for example SCRUM-4.')
      return
    }

    setTicketKey(key)
    setLoading(true)

    const controller = new AbortController()
    activeRequest.current = controller

    const timeout = window.setTimeout(() => controller.abort(), 30000)

    try {
      const response = await fetch(
        `/api/jira/requirements/preview?ticketKey=${encodeURIComponent(key)}`,
        { signal: controller.signal },
      )

      const data: unknown = await response.json().catch(() => null)

      if (activeRequest.current !== controller) return

      if (controller.signal.aborted) {
        throw new Error('Request timed out')
      }

      if (!response.ok) {
        const message =
          isObject(data) && typeof data.message === 'string'
            ? data.message
            : response.status === 404
              ? 'The Jira ticket was not found or is not accessible.'
              : response.status === 503
                ? 'Jira is unavailable. Check the backend configuration and try again.'
                : `Could not preview the ticket (HTTP ${response.status}).`

        throw new Error(message)
      }

      if (!isJiraPreview(data)) {
        throw new Error('The backend returned an unexpected Jira preview.')
      }

      setPreview(data)
    } catch (failure) {
      if (activeRequest.current !== controller) return

      if (controller.signal.aborted) {
        setError('The Jira preview took too long. Please try again.')
      } else if (failure instanceof TypeError) {
        setError('Unable to reach the backend. Check that it is running.')
      } else {
        setError(
          failure instanceof Error
            ? failure.message
            : 'Could not preview the Jira ticket.',
        )
      }
    } finally {
      window.clearTimeout(timeout)

      if (activeRequest.current === controller) {
        activeRequest.current = null
        setLoading(false)
      }
    }
  }

  return (
    <section
      className="form-panel jira-panel"
      aria-labelledby="jira-preview-heading"
    >
      <h2 id="jira-preview-heading">Preview a Jira ticket</h2>
      <p>Retrieve a ticket to review its requirements. This preview is not saved.</p>

      <form onSubmit={handleSubmit} className="jira-preview-form">
        <label htmlFor="jira-ticket-key">Ticket key</label>

        <div className="jira-input-row">
          <input
            id="jira-ticket-key"
            value={ticketKey}
            onChange={(event) => {
              setTicketKey(event.target.value)
              setError('')
              setPreview(null)
            }}
            placeholder="SCRUM-4"
            autoComplete="off"
            spellCheck={false}
            disabled={loading}
            required
          />

          <button type="submit" disabled={loading}>
            {loading ? 'Loading...' : 'Preview ticket'}
          </button>
        </div>
      </form>

      {loading && <p role="status">Retrieving the Jira ticket...</p>}

      {error && (
        <p className="generation-error" role="alert">
          {error}
        </p>
      )}

      {preview && (
        <div className="jira-preview">
          <p role="status">Preview loaded for {preview.ticketKey}.</p>

          <h3>{preview.title}</h3>

          <h4>Description</h4>
          <p className="requirement-text">
            {preview.description || 'This ticket has no description.'}
          </p>

          <h4>Acceptance criteria</h4>
          <p className="requirement-text">
            {preview.acceptanceCriteria ||
              'Acceptance criteria have not been separated from the description. Review the ticket text above.'}
          </p>
          <div className="jira-input-row">
            <button
              type="button"
              disabled={disabled || loading}
              onClick={() => onUsePreview(preview)}
            >
              Use this requirement
            </button>
          </div>
        </div>
      )}
    </section>
  )
}

export default JiraRequirementForm