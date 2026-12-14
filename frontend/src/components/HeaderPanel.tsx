import type { ApiError } from '../api/client'
import type { Status, Vehicle } from '../api/types'
import { SCREEN } from '../labels'
import { StatusBadge } from './StatusBadge'
import styles from './HeaderPanel.module.css'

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

export function HeaderPanel(props: Props) {
  const { isNew, vehicles, vehicleId, readOnly, pending, errors } = props
  const busy = pending !== null
  const selected = vehicles?.find((vehicle) => vehicle.id === vehicleId)
  const vehicleErrorId = 'err-vehicle_id'
  const nameErrorId = 'err-inspector_name'

  return (
    <aside className={styles.panel} aria-label={SCREEN.title}>
      <div className={styles.fields}>
        <div className={styles.field}>
          <label htmlFor="field-vehicle_id" className={styles.label}>
            {SCREEN.vehicle}
          </label>
          {isNew ? (
            <>
              <select
                id="field-vehicle_id"
                className="input"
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
                <p className={styles.inlineError}>
                  {SCREEN.vehiclesFailed}: {props.vehiclesError.message}{' '}
                  <button type="button" className={styles.link} onClick={props.onRetryVehicles}>
                    {SCREEN.retry}
                  </button>
                </p>
              )}
              {errors.vehicle.length > 0 && (
                <ul className="field-error" id={vehicleErrorId}>
                  {errors.vehicle.map((message) => (
                    <li key={message}>{message}</li>
                  ))}
                </ul>
              )}
            </>
          ) : (
            // E3 cannot change vehicle_id, so an existing inspection shows the vehicle as text.
            <p id="field-vehicle_id" className={styles.value} tabIndex={-1}>
              {selected ? (
                <>
                  <span className="mono">{selected.plate_number}</span> · {selected.brand} {selected.model} {selected.year}
                </>
              ) : (
                <span className="mono">#{vehicleId}</span>
              )}
            </p>
          )}
        </div>

        <div className={styles.field}>
          <label htmlFor="field-inspector_name" className={styles.label}>
            {SCREEN.inspector}
          </label>
          <input
            id="field-inspector_name"
            className="input"
            type="text"
            autoComplete="name"
            value={props.inspectorName}
            disabled={readOnly}
            aria-invalid={errors.inspector.length > 0 ? true : undefined}
            aria-describedby={errors.inspector.length > 0 ? nameErrorId : undefined}
            onChange={(event) => props.onInspectorName(event.target.value)}
          />
          {errors.inspector.length > 0 && (
            <ul className="field-error" id={nameErrorId}>
              {errors.inspector.map((message) => (
                <li key={message}>{message}</li>
              ))}
            </ul>
          )}
        </div>

        <div className={styles.field}>
          <label className={styles.switch}>
            <input
              id="field-has_key"
              type="checkbox"
              role="switch"
              checked={props.hasKey}
              disabled={readOnly}
              onChange={(event) => props.onHasKey(event.target.checked)}
            />
            <span className={styles.track} aria-hidden="true" />
            <span className={styles.switchText}>
              {SCREEN.hasKey}
              <span className={styles.switchState}>{props.hasKey ? SCREEN.keyOn : SCREEN.keyOff}</span>
            </span>
          </label>
        </div>
      </div>

      <dl className={styles.facts}>
        <div>
          <dt className={styles.srOnly}>{SCREEN.statusTerm}</dt>
          <dd>
            <StatusBadge status={props.status} />
          </dd>
        </div>
        <div>
          <dt className={styles.srOnly}>{SCREEN.versionTerm}</dt>
          <dd className="mono">{props.version === null ? SCREEN.notSaved : SCREEN.version(props.version)}</dd>
        </div>
        <div>
          <dt className={styles.srOnly}>{SCREEN.progressTerm}</dt>
          <dd className={styles.progress}>
            <span className="mono">{SCREEN.progress(props.filled, props.total)}</span>
            <span className={styles.bar} aria-hidden="true">
              <span className={styles.barFill} style={{ width: `${(props.filled / props.total) * 100}%` }} />
            </span>
          </dd>
        </div>
      </dl>

      {readOnly ? (
        <p className={styles.readOnly}>{SCREEN.readOnly}</p>
      ) : (
        <div className={styles.actions} role="group" aria-label={SCREEN.actions}>
          <button type="button" className="btn" disabled={busy} onClick={props.onSave}>
            {pending === 'save' ? SCREEN.saving : SCREEN.save}
          </button>
          <button type="button" className="btn btn-primary" disabled={busy} onClick={props.onSubmit}>
            {pending === 'submit' ? SCREEN.submitting : SCREEN.submit}
          </button>
        </div>
      )}
    </aside>
  )
}
