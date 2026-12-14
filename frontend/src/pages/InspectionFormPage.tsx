import { useQueryClient } from '@tanstack/react-query'
import { useEffect, useReducer, useRef, useState } from 'react'
import { useBlocker, useNavigate, useParams } from 'react-router'
import { toast } from 'sonner'
import { ApiError } from '../api/client'
import { inspectionKey, isUuid, useInspection, useSaveInspection, useSubmitInspection, useVehicles } from '../api/hooks'
import type { FieldError, Inspection, Status } from '../api/types'
import { ConflictBanner } from '../components/ConflictBanner'
import { ErrorSummary, type SummaryLink } from '../components/ErrorSummary'
import { HeaderPanel, type Pending } from '../components/HeaderPanel'
import { PointRow } from '../components/PointRow'
import { SectionCard } from '../components/SectionCard'
import { POINTS, POINTS_BY_SECTION, SECTIONS } from '../checklist'
import { conflictKind, toFieldErrors } from '../form/errors'
import {
  emptyForm,
  filledCount,
  formReducer,
  fromInspection,
  isDirty,
  isEngineLocked,
  toItems,
  type FormAction,
  type FormState,
} from '../form/model'
import { validateForm, type FieldErrors } from '../form/validate'
import { SCREEN, SECTION_LABEL, STATUS_LABEL, TOAST } from '../labels'
import { NotFound } from './NotFound'
import styles from './InspectionFormPage.module.css'

const READ_ONLY_STATUSES: readonly Status[] = ['SUBMITTED', 'APPROVED']

// Error summary links in screen order; the first one is also where focus goes after a failed check.
function summaryLinks(fieldErrors: FieldErrors): SummaryLink[] {
  const links: SummaryLink[] = []
  if (fieldErrors['vehicle_id']) links.push({ id: 'field-vehicle_id', text: SCREEN.vehicle })
  if (fieldErrors['inspector_name']) links.push({ id: 'field-inspector_name', text: SCREEN.inspector })
  for (const point of POINTS) {
    const messages = fieldErrors[`items.${point.point_code}`]
    if (messages) links.push({ id: `field-items.${point.point_code}`, text: `${point.label}: ${messages[0]}` })
  }
  // has_key is a form field in the error map but the switch carries no message of its own.
  const hasKeyErrors = fieldErrors['has_key']
  if (hasKeyErrors) links.push({ id: 'field-has_key', text: `${SCREEN.hasKey}: ${hasKeyErrors[0]}` })
  return links
}

// Route element for /inspections/:id, where the id "new" means an inspection not saved yet. One
// route serves both URLs so React keeps the page mounted when a create moves it from
// /inspections/new to the new id. Any other route change resets the form (key).
export function InspectionFormPage() {
  const { id: routeId } = useParams()
  const id = routeId === 'new' ? undefined : routeId
  const [adoptedId, setAdoptedId] = useState<string | null>(null)
  const key = id === undefined || id === adoptedId ? 'new' : id
  return <FormLoader key={key} id={id} onCreated={setAdoptedId} />
}

function FormLoader({ id, onCreated }: { id: string | undefined; onCreated: (id: string) => void }) {
  const query = useInspection(id)
  if (id !== undefined && !isUuid(id)) return <NotFound />
  if (id !== undefined) {
    if (query.error?.status === 404) return <NotFound />
    if (query.error && !query.data) {
      return (
        <main className={styles.page}>
          <div className={styles.loadError} role="alert">
            <span>
              {SCREEN.loadFailed}: {query.error.message}
            </span>
            <button type="button" className="btn" onClick={() => void query.refetch()}>
              {SCREEN.retry}
            </button>
          </div>
        </main>
      )
    }
    if (!query.data) {
      return (
        <main className={styles.page} aria-busy="true">
          <div className={styles.skeleton} role="status" aria-label={SCREEN.loadingInspection}>
            <div className={styles.skeletonBlock} />
            <div className={styles.skeletonBlock} />
            <div className={styles.skeletonBlock} />
          </div>
        </main>
      )
    }
  }
  return <InspectionForm id={id} inspection={query.data} onCreated={onCreated} />
}

function errorOf(error: unknown): ApiError {
  return error instanceof ApiError ? error : new ApiError(0, error instanceof Error ? error.message : String(error))
}

// Keys of the form fields cleared when the user edits them.
function errorKeys(action: FormAction): string[] | 'engine' | null {
  switch (action.type) {
    case 'vehicle':
      return ['vehicle_id']
    case 'inspectorName':
      return ['inspector_name']
    case 'condition':
    case 'clear':
    case 'note':
    case 'photos':
      return [`items.${action.code}`]
    case 'hasKey':
      return 'engine'
    default:
      return null
  }
}

interface FormProps {
  id: string | undefined
  inspection: Inspection | undefined
  onCreated: (id: string) => void
}

function InspectionForm({ id, inspection, onCreated }: FormProps) {
  const isNew = id === undefined
  const queryClient = useQueryClient()
  const navigate = useNavigate()
  const vehicles = useVehicles()
  const saveMutation = useSaveInspection()
  const submitMutation = useSubmitInspection()

  // Initial state is read once: later query updates must not overwrite what the user typed.
  const [state, dispatch] = useReducer(formReducer, inspection, (initial) =>
    initial ? fromInspection(initial) : emptyForm(),
  )
  const [baseline, setBaseline] = useState<FormState>(() => (inspection ? fromInspection(inspection) : emptyForm()))
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})
  const [unmatched, setUnmatched] = useState<FieldError[]>([])
  const [stale, setStale] = useState(false)
  const [pending, setPending] = useState<Pending>(null)
  const [reloading, setReloading] = useState(false)

  // Set by a failed client or server check; the effect moves focus once the errors are rendered.
  const focusFirstError = useRef(false)
  useEffect(() => {
    if (!focusFirstError.current) return
    focusFirstError.current = false
    const first = summaryLinks(fieldErrors)[0]
    if (first) document.getElementById(first.id)?.focus()
  }, [fieldErrors])

  const status: Status = inspection?.status ?? 'DRAFT'
  const readOnly = READ_ONLY_STATUSES.includes(status)
  const dirty = isDirty(state, baseline)

  // The blocker and beforeunload read the latest values through refs, so a baseline set just
  // before navigate() (after a create) is seen without waiting for a re-render.
  const stateRef = useRef(state)
  const baselineRef = useRef(baseline)
  const readOnlyRef = useRef(readOnly)
  useEffect(() => {
    stateRef.current = state
    readOnlyRef.current = readOnly
  })
  const shouldBlock = () => !readOnlyRef.current && isDirty(stateRef.current, baselineRef.current)

  const blocker = useBlocker(({ currentLocation, nextLocation }) => {
    return currentLocation.pathname !== nextLocation.pathname && shouldBlock()
  })
  useEffect(() => {
    if (blocker.state !== 'blocked') return
    if (window.confirm(SCREEN.leaveConfirm)) blocker.proceed()
    else blocker.reset()
  }, [blocker])

  useEffect(() => {
    if (!dirty || readOnly) return
    const warn = (event: BeforeUnloadEvent) => {
      event.preventDefault()
      event.returnValue = ''
    }
    window.addEventListener('beforeunload', warn)
    return () => window.removeEventListener('beforeunload', warn)
  }, [dirty, readOnly])

  function updateBaseline(next: FormState) {
    baselineRef.current = next
    setBaseline(next)
  }

  function edit(action: FormAction) {
    dispatch(action)
    const keys = errorKeys(action)
    if (keys === null) return
    setFieldErrors((current) => {
      const next = { ...current }
      if (keys === 'engine') {
        for (const point of POINTS_BY_SECTION.ENGINE) delete next[`items.${point.point_code}`]
      } else {
        for (const key of keys) delete next[key]
      }
      return next
    })
  }

  function showServerErrors(error: ApiError) {
    const { byField, unmatched: rest } = toFieldErrors(error.errors)
    focusFirstError.current = true
    setFieldErrors(byField)
    setUnmatched(rest)
  }

  // Reads the latest inspection from the server and makes it the form and baseline.
  async function loadLatest(inspectionId: string): Promise<Inspection | null> {
    try {
      await queryClient.refetchQueries({ queryKey: inspectionKey(inspectionId), exact: true }, { throwOnError: true })
    } catch {
      return null
    }
    const latest = queryClient.getQueryData<Inspection>(inspectionKey(inspectionId)) ?? null
    if (latest) {
      const next = fromInspection(latest)
      dispatch({ type: 'reset', state: next })
      updateBaseline(next)
      setFieldErrors({})
      setUnmatched([])
      setStale(false)
    }
    return latest
  }

  async function reloadLatest() {
    if (id === undefined) return
    setReloading(true)
    try {
      if (!(await loadLatest(id))) toast.error(TOAST.reloadFailed)
    } finally {
      setReloading(false)
    }
  }

  // Shows one failed request. `inspectionId` is where a conflict can be re-read from.
  async function reportFailure(error: ApiError, inspectionId: string | undefined, toastMessage: (message: string) => string) {
    const kind = conflictKind(error)
    if (kind === 'stale') {
      setStale(true)
      toast.error(error.message)
      return
    }
    if (kind === 'locked') {
      const latest = inspectionId === undefined ? null : await loadLatest(inspectionId)
      toast.error(latest ? TOAST.locked(STATUS_LABEL[latest.status]) : error.message)
      return
    }
    showServerErrors(error)
    toast.error(toastMessage(error.message))
  }

  function validate(): boolean {
    const errors = validateForm(state, isNew)
    setUnmatched([])
    if (Object.keys(errors).length === 0) {
      setFieldErrors({})
      return true
    }
    focusFirstError.current = true
    setFieldErrors(errors)
    toast.error(TOAST.checkMarked)
    return false
  }

  // E2 or E3. Returns the saved inspection, or null after showing why it failed.
  async function persist(failureToast: (message: string) => string): Promise<Inspection | null> {
    const sent = state
    const header = { inspector_name: sent.inspectorName.trim(), has_key: sent.hasKey, items: toItems(sent) }
    try {
      const saved =
        id === undefined || inspection === undefined
          ? await saveMutation.mutateAsync({ body: { vehicle_id: sent.vehicleId!, ...header } })
          : await saveMutation.mutateAsync({ id, body: { version: inspection.version, ...header } })
      updateBaseline(sent)
      return saved
    } catch (error) {
      await reportFailure(errorOf(error), id, failureToast)
      return null
    }
  }

  async function handleSave() {
    if (!validate()) return
    setPending('save')
    try {
      const saved = await persist(TOAST.saveFailed)
      if (!saved) return
      setUnmatched([])
      toast.success(TOAST.saved(saved.version))
      if (isNew) {
        onCreated(saved.id)
        void navigate(`/inspections/${saved.id}`, { replace: true })
      }
    } finally {
      setPending(null)
    }
  }

  async function handleSubmit() {
    if (!validate()) return
    setPending('submit')
    try {
      let target = id
      const savesFirst = isNew || dirty
      if (savesFirst) {
        const saved = await persist(TOAST.saveFailed)
        if (!saved) return
        target = saved.id
        if (isNew) {
          onCreated(saved.id)
          void navigate(`/inspections/${saved.id}`, { replace: true })
        }
      }
      if (target === undefined) return
      try {
        await submitMutation.mutateAsync({ id: target, actor: state.inspectorName.trim() })
        setUnmatched([])
        setFieldErrors({})
        toast.success(TOAST.submitted)
      } catch (error) {
        await reportFailure(errorOf(error), target, savesFirst ? TOAST.savedButSubmitFailed : TOAST.submitFailed)
      }
    } finally {
      setPending(null)
    }
  }

  const filled = filledCount(state)
  const sectionErrorLinks = summaryLinks(fieldErrors)

  return (
    <main className={styles.page}>
      <div className={styles.heading}>
        <h1 className={styles.title}>{isNew ? SCREEN.newTitle : SCREEN.title}</h1>
        {!isNew && <span className={`${styles.sub} mono`}>{id}</span>}
      </div>

      <HeaderPanel
        isNew={isNew}
        vehicles={vehicles.data}
        vehiclesLoading={vehicles.isPending && !vehicles.error}
        vehiclesError={vehicles.error}
        onRetryVehicles={() => void vehicles.refetch()}
        vehicleId={state.vehicleId}
        inspectorName={state.inspectorName}
        hasKey={state.hasKey}
        status={status}
        version={inspection?.version ?? null}
        filled={filled}
        total={POINTS.length}
        readOnly={readOnly}
        pending={pending}
        errors={{ vehicle: fieldErrors['vehicle_id'] ?? [], inspector: fieldErrors['inspector_name'] ?? [] }}
        onVehicle={(vehicleId) => edit({ type: 'vehicle', vehicleId })}
        onInspectorName={(value) => edit({ type: 'inspectorName', value })}
        onHasKey={(value) => edit({ type: 'hasKey', value })}
        onSave={() => void handleSave()}
        onSubmit={() => void handleSubmit()}
      />

      <div className={styles.main}>
        {stale && <ConflictBanner reloading={reloading} onReload={() => void reloadLatest()} />}
        <ErrorSummary fieldLinks={sectionErrorLinks} unmatched={unmatched} />
        {SECTIONS.map((section) => {
          const points = POINTS_BY_SECTION[section]
          const sectionFilled = points.filter((point) => state.points[point.point_code]!.condition !== null).length
          return (
            <SectionCard key={section} title={SECTION_LABEL[section]} filled={sectionFilled} total={points.length}>
              {points.map((point) => (
                <PointRow
                  key={point.point_code}
                  point={point}
                  draft={state.points[point.point_code]!}
                  readOnly={readOnly}
                  locked={isEngineLocked(state, point.point_code)}
                  errors={fieldErrors[`items.${point.point_code}`] ?? []}
                  onCondition={(code, value) => edit({ type: 'condition', code, value })}
                  onClear={(code) => edit({ type: 'clear', code })}
                  onNote={(code, value) => edit({ type: 'note', code, value })}
                  onPhotos={(code, value) => edit({ type: 'photos', code, value })}
                />
              ))}
            </SectionCard>
          )
        })}
      </div>
    </main>
  )
}
