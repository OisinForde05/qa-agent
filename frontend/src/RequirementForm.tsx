import { useRef, useState } from 'react'
import type { FormEvent } from 'react'
import JiraRequirementForm from './JiraRequirementForm'
import type { JiraRequirementPreview } from './JiraRequirementForm'
import useStoredInput from './useStoredInput'

type Requirement = {
  id: number
  title: string
  description: string
  acceptanceCriteria: string
}

function isErrorResponse(data: unknown): data is { message: string } {
  return (
    typeof data === 'object' &&
    data !== null &&
    'message' in data &&
    typeof data.message === 'string'
  )
}

type RequirementFormProps = {
  onSaved: () => void
}

function RequirementForm({ onSaved }: RequirementFormProps) {
  const [title, setTitle] = useStoredInput('qa-agent.requirement.title',)
  const titleRef = useRef<HTMLInputElement>(null)
  const [description, setDescription] = useStoredInput('qa-agent.requirement.description',)
  const [acceptanceCriteria, setAcceptanceCriteria] = useStoredInput('qa-agent.requirement.acceptanceCriteria',)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [submitted, setSubmitted] = useState<Requirement | null>(null)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
  event.preventDefault()

  if (submitting) return

  setError('')
  setSubmitted(null)

  const requirement: Omit<Requirement, 'id'> = {
    title: title.trim(),
    description: description.trim(),
    acceptanceCriteria: acceptanceCriteria.trim(),
  }

  if (
    !requirement.title ||
    !requirement.description ||
    !requirement.acceptanceCriteria
  ) {
    setError('Complete all fields. Spaces alone are not accepted.')
    return
  }

  setSubmitting(true)

  const controller = new AbortController()
  const timeout = window.setTimeout(() => controller.abort(), 30_000)

  try {
    const response = await fetch('/api/requirements', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify(requirement),
      signal: controller.signal,
    })

    if (!response.ok) {
      const details: unknown = await response.json().catch(
        (caught: unknown) => {
          if (controller.signal.aborted) {
            throw caught
          }

          return null
        },
      )

      if (response.status >= 500) {
        setError(
          'The backend could not confirm submission. Check the saved requirements before trying again.',
        )
      } else if (isErrorResponse(details)) {
        setError(details.message)
      } else {
        setError(
          `The requirement could not be accepted (HTTP ${response.status}).`,
        )
      }

      return
    }

    const accepted: Requirement = await response.json()
    setSubmitted(accepted)

    setTitle('')
    setDescription('')
    setAcceptanceCriteria('')

    onSaved()
  } catch {
    if (controller.signal.aborted) {
      setError(
        'Submission timed out. The requirement may have been saved. Copy your entered details, then refresh and check the saved list before submitting again.',
      )
    } else {
      setError(
        'Unable to confirm whether the requirement was saved. Check the backend connection, copy your entered details, then refresh and check the saved list before submitting again.',
      )
    }
  } finally {
    window.clearTimeout(timeout)
    setSubmitting(false)
  }
}

function handleUsePreview(preview: JiraRequirementPreview) {
  if (submitting) return

  const hasContent = Boolean(
    title || description || acceptanceCriteria
  )

  if (
    hasContent &&
    !window.confirm(
      `Replace the current form contents with ${preview.ticketKey}? Unsaved edits will be lost.`,
    )
  ) {
    return
  }

  setTitle(preview.title)
  setDescription(preview.description)
  setAcceptanceCriteria(preview.acceptanceCriteria)

  setError('')
  setSubmitted(null)

  titleRef.current?.focus()
}

  return (
  <>
    <JiraRequirementForm
      onUsePreview={handleUsePreview}
      disabled={submitting}
    />

    <div className="form-panel">
      <section className="requirement-panel">
      <h2>Submit a requirement</h2>
      <p>Enter a requirement to validate and save it.</p>

      <form onSubmit={handleSubmit}>
        <fieldset disabled={submitting}>
          <legend>Requirement details</legend>

          <label htmlFor="requirement-title">Title</label>
          <input
            ref={titleRef}
            id="requirement-title"
            value={title}
            onChange={(event) => setTitle(event.target.value)}
            required
          />

          <label htmlFor="requirement-description">Description</label>
          <textarea
            id="requirement-description"
            value={description}
            onChange={(event) => setDescription(event.target.value)}
            rows={4}
            required
          />

          <label htmlFor="requirement-criteria">Acceptance criteria</label>
          <textarea
            id="requirement-criteria"
            value={acceptanceCriteria}
            onChange={(event) => setAcceptanceCriteria(event.target.value)}
            rows={5}
            required
          />

          <button type="submit">
            {submitting ? 'Submitting...' : 'Submit requirement'}
          </button>
        </fieldset>
      </form>

      {error && <p role="alert">{error}</p>}

      {submitted && (
        <section className="requirement-preview">
          <h3>Saved requirement</h3>
          <p role="status">
            Requirement #{submitted.id} was saved successfully.
          </p>

          <h4>{submitted.title}</h4>
          <p>{submitted.description}</p>

          <h4>Acceptance criteria</h4>
          <p>{submitted.acceptanceCriteria}</p>
        </section>
      )}
      </section>
    </div>
  </>
)
}

export default RequirementForm
