import type {FormEvent, KeyboardEvent} from 'react'
import {useId, useMemo, useState} from 'react'

type Props = {
  locations: string[] | null
  busy: boolean
  onSubmit: (location: string) => void
}

function normalize(value: string) {
  return value.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase().trim()
}

export default function LocationPicker({ locations, busy, onSubmit }: Props) {
  const id = useId()
  const [query, setQuery] = useState('')
  const [open, setOpen] = useState(false)
  const [active, setActive] = useState(0)

  const matches = useMemo(() => {
    const needle = normalize(query)
    if (!needle || !locations) return []
    return locations
      .filter((location) => normalize(location).includes(needle))
      .sort((a, b) => Number(!normalize(a).startsWith(needle)) - Number(!normalize(b).startsWith(needle)))
  }, [query, locations])

  const selected = locations?.find((location) => normalize(location) === normalize(query)) ?? null
  const showList = open && matches.length > 0 && !(matches.length === 1 && matches[0] === selected)

  function choose(location: string) {
    setQuery(location)
    setOpen(false)
  }

  function onKeyDown(event: KeyboardEvent<HTMLInputElement>) {
    if (event.key === 'ArrowDown' && matches.length) {
      event.preventDefault()
      setOpen(true)
      setActive((index) => (index + 1) % matches.length)
    } else if (event.key === 'ArrowUp' && matches.length) {
      event.preventDefault()
      setOpen(true)
      setActive((index) => (index - 1 + matches.length) % matches.length)
    } else if (event.key === 'Enter' && showList) {
      event.preventDefault()
      choose(matches[active])
    } else if (event.key === 'Escape') {
      setOpen(false)
    }
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (selected) onSubmit(selected)
  }

  return (
    <form className="location-guess" onSubmit={submit}>
      <div>
        <h3>Last chance!</h3>
        <p>Which location did the crew see? Guess right and you win anyway.</p>
        <p className="location-hint">Hint: every location is a <strong>capital city in Europe</strong>.</p>
      </div>
      <div className="combobox">
        <input
          type="text"
          role="combobox"
          aria-label="Location"
          aria-expanded={showList}
          aria-controls={id + '-list'}
          aria-autocomplete="list"
          aria-activedescendant={showList ? id + '-' + active : undefined}
          autoComplete="off"
          placeholder={locations === null ? 'Loading locations…' : 'Start typing a city…'}
          disabled={busy || locations === null}
          value={query}
          onChange={(event) => {
            setQuery(event.target.value)
            setActive(0)
            setOpen(true)
          }}
          onFocus={() => setOpen(true)}
          onBlur={() => setOpen(false)}
          onKeyDown={onKeyDown}
        />
        {showList && (
          <ul id={id + '-list'} role="listbox" className="combobox-list">
            {matches.map((location, index) => (
              <li
                key={location}
                id={id + '-' + index}
                role="option"
                aria-selected={index === active}
                className={index === active ? 'active' : undefined}
                onMouseDown={(event) => {
                  event.preventDefault()
                  choose(location)
                }}
                onMouseEnter={() => setActive(index)}
              >
                {location}
              </li>
            ))}
          </ul>
        )}
        {open && normalize(query) && matches.length === 0 && (
          <p className="combobox-empty">No matching location.</p>
        )}
      </div>
      <button disabled={busy || !selected}>Submit guess</button>
    </form>
  )
}
