import type { ApiError } from '../api/client'
import type { Status, Vehicle } from '../api/types'
import { SCREEN } from '../labels'
import { StatusBadge } from './StatusBadge'
import { buttonPrimary, buttonSecondary, fieldError, fieldLabel, input } from './ui'

export type Pending = 'save' | 'submit' | null

interface Props {
  isNew: boolean
  vehicles: Vehicle[] | undefined
  vehiclesLoading: boolean
  vehiclesError: ApiError | null
  onRetryVehicles: () => void
  vehicleId: number | null
  inspectorName: string
  hasKey: boolean
  status: Status
  version: number | null
  filled: number
  total: number
  readOnly: boolean
  pending: Pending
  errors: { vehicle: string[]; inspector: string[] }
  onVehicle: (id: number) => void
  onInspectorName: (value: string) => void
  onHasKey: (value: boolean) => void
  onSave: () => void
  onSubmit: () => void
}

function vehicleText(vehicle: Vehicle): string {
  return `${vehicle.plate_number} · ${vehicle.brand} ${vehicle.model} ${vehicle.year}`
}

// Header fields, then status, version, progress and the two actions. At lg and up this is the sticky left
// panel; below lg the status block becomes a bar fixed to the bottom of the screen.
export function HeaderPanel(props: Props) {
  const { isNew, vehicles, vehicleId, readOnly, pending, errors, filled, total } = props
  const busy = pending !== null
  const selected = vehicles?.find((vehicle) => vehicle.id === vehicleId)
  const vehicleErrorId = 'err-vehicle_id'
  const nameErrorId = 'err-inspector_name'
  const remaining = total - filled

  return (
    <aside
      aria-label={SCREEN.panel}
      className="rounded-lg border border-zinc-200 bg-white p-4 shadow-xs sm:p-5 lg:sticky lg:top-6"
    >
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-1">
        <div className="min-w-0 space-y-1.5">
          <label htmlFor="field-vehicle_id" className={fieldLabel}>
            {SCREEN.vehicle}
          </label>
          {isNew ? (
            <>
              <select
                id="field-vehicle_id"
                className={`${input} h-10 py-0`}
                value={vehicleId ?? ''}
                disabled={props.vehiclesLoading || vehicles === undefined || readOnly}
                aria-invalid={errors.vehicle.length > 0 ? true : undefined}
                aria-describedby={errors.vehicle.length > 0 ? vehicleErrorId : undefined}
                onChange={(event) => props.onVehicle(Number(event.target.value))}
              >
                <option value="" disabled>
                  {props.vehiclesLoading ? SCREEN.vehiclesLoading : SCREEN.vehiclePlaceholder}
                </option>
                {vehicles?.map((vehicle) => (
                  <option key={vehicle.id} value={vehicle.id}>
                    {vehicleText(vehicle)}
                  </option>
                ))}
              </select>
              {props.vehiclesError && (
                <p className="text-sm text-red-600">
                  {SCREEN.vehiclesFailed}: {props.vehiclesError.message}{' '}
                  <button
                    type="button"
                    className="font-medium text-zinc-900 underline underline-offset-4"
                    onClick={props.onRetryVehicles}
                  >
                    {SCREEN.retry}
                  </button>
                </p>
              )}
              {errors.vehicle.length > 0 && (
                <ul className={fieldError} id={vehicleErrorId}>
                  {errors.vehicle.map((message) => (
                    <li key={message}>{message}</li>
                  ))}
                </ul>
              )}
            </>
          ) : (
            // E3 cannot change vehicle_id, so an existing inspection shows the vehicle as text.
            <p id="field-vehicle_id" className="py-1 text-sm break-words text-zinc-900" tabIndex={-1}>
              {selected ? (
                <>
                  <span className="font-mono font-semibold">{selected.plate_number}</span> · {selected.brand}{' '}
                  {selected.model} {selected.year}
                </>
              ) : (
                <span className="font-mono">#{vehicleId}</span>
              )}
            </p>
          )}
        </div>

        <div className="min-w-0 space-y-1.5">
          <label htmlFor="field-inspector_name" className={fieldLabel}>
            {SCREEN.inspector}
          </label>
          <input
            id="field-inspector_name"
            className={`${input} h-10`}
            type="text"
            autoComplete="name"
            value={props.inspectorName}
            disabled={readOnly}
            aria-invalid={errors.inspector.length > 0 ? true : undefined}
            aria-describedby={errors.inspector.length > 0 ? nameErrorId : undefined}
            onChange={(event) => props.onInspectorName(event.target.value)}
          />
          {errors.inspector.length > 0 && (
            <ul className={fieldError} id={nameErrorId}>
              {errors.inspector.map((message) => (
                <li key={message}>{message}</li>
              ))}
            </ul>
          )}
        </div>

        <label className="relative flex min-h-11 cursor-pointer items-center gap-3 has-disabled:cursor-not-allowed sm:col-span-2 lg:col-span-1">
          <input
            id="field-has_key"
            type="checkbox"
            role="switch"
            checked={props.hasKey}
            disabled={readOnly}
            onChange={(event) => props.onHasKey(event.target.checked)}
            className="peer absolute top-0 left-0 size-11 cursor-pointer opacity-0 disabled:cursor-not-allowed"
          />
          <span
            aria-hidden="true"
            className="relative h-6 w-11 shrink-0 rounded-full bg-zinc-300 transition-colors peer-checked:bg-zinc-900 peer-focus-visible:outline-2 peer-focus-visible:outline-offset-2 peer-focus-visible:outline-blue-600 peer-disabled:opacity-50 after:absolute after:top-0.5 after:left-0.5 after:size-5 after:rounded-full after:bg-white after:shadow-xs after:transition-transform peer-checked:after:translate-x-5"
          />
          <span className="flex flex-col leading-tight">
            <span className="text-sm font-medium text-zinc-900">{SCREEN.hasKey}</span>
            <span className="text-sm text-zinc-600">{props.hasKey ? SCREEN.keyOn : SCREEN.keyOff}</span>
          </span>
        </label>
      </div>

      <div className="fixed inset-x-0 bottom-0 z-10 border-t border-zinc-200 bg-white px-4 py-3 sm:px-6 lg:static lg:mt-5 lg:px-0 lg:pt-5 lg:pb-0">
        <div className="mx-auto flex max-w-7xl flex-col gap-3 md:flex-row md:items-center md:justify-between md:gap-6 lg:flex-col lg:items-stretch lg:gap-5">
          <dl className="flex flex-wrap items-center gap-x-4 gap-y-2 lg:grid lg:grid-cols-[auto_1fr] lg:gap-y-3">
            <div>
              <dt className="sr-only">{SCREEN.statusTerm}</dt>
              <dd>
                <StatusBadge status={props.status} />
              </dd>
            </div>
            <div>
              <dt className="sr-only">{SCREEN.versionTerm}</dt>
              <dd className="text-sm text-zinc-600">
                {props.version === null ? (
                  SCREEN.notSaved
                ) : (
                  <span className="font-mono text-xs tabular-nums">{SCREEN.version(props.version)}</span>
                )}
              </dd>
            </div>
            <div className="lg:col-span-2">
              <dt className="sr-only">{SCREEN.progressTerm}</dt>
              <dd className="flex items-center gap-2 lg:flex-col lg:items-stretch lg:gap-2">
                <span className="text-sm text-zinc-900 tabular-nums">
                  <span className="lg:hidden">
                    {filled}/{total}
                  </span>
                  <span className="hidden lg:inline">{SCREEN.progress(filled, total)}</span>
                </span>
                <span aria-hidden="true" className="block h-1.5 w-20 overflow-hidden rounded-full bg-zinc-200 lg:w-full">
                  <span
                    className="block h-full rounded-full bg-zinc-900 transition-[width] duration-200 ease-out"
                    style={{ width: `${(filled / total) * 100}%` }}
                  />
                </span>
              </dd>
            </div>
          </dl>

          {!readOnly && (
            <div
              role="group"
              aria-label={SCREEN.actions}
              className="flex flex-wrap items-center gap-x-3 gap-y-2 lg:flex-col lg:items-stretch"
            >
              {remaining > 0 && (
                <p className="basis-full text-sm text-zinc-600 md:basis-auto lg:order-last lg:text-center">
                  {SCREEN.remaining(remaining)}
                </p>
              )}
              <button type="button" className={`${buttonSecondary} flex-1 md:flex-none`} disabled={busy} onClick={props.onSave}>
                {pending === 'save' ? SCREEN.saving : SCREEN.save}
              </button>
              <button type="button" className={`${buttonPrimary} flex-1 md:flex-none`} disabled={busy} onClick={props.onSubmit}>
                {pending === 'submit' ? SCREEN.submitting : SCREEN.submit}
              </button>
            </div>
          )}
        </div>
      </div>
    </aside>
  )
}
