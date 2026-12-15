import { createElement } from 'react'
import {
  Camera, Check, ChevronRight, ClipboardList, Clock, House, LockKeyhole, Mail, MapPin,
  PackageOpen, ScanSearch, Search, Sparkles, Sun, UserRound,
} from 'lucide'

// Draws the same SVG that lucide's createIcons() made, as a React element.
const ICONS = {
  camera: Camera,
  check: Check,
  'chevron-right': ChevronRight,
  'clipboard-list': ClipboardList,
  clock: Clock,
  house: House,
  'lock-keyhole': LockKeyhole,
  mail: Mail,
  'map-pin': MapPin,
  'package-open': PackageOpen,
  'scan-search': ScanSearch,
  search: Search,
  sparkles: Sparkles,
  sun: Sun,
  'user-round': UserRound,
}

export function Icon({ name, size = 18 }) {
  return (
    <svg
      xmlns="http://www.w3.org/2000/svg"
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      className={`lucide lucide-${name}`}
      aria-hidden="true"
    >
      {ICONS[name].map(([tag, attrs], index) => createElement(tag, { key: index, ...attrs }))}
    </svg>
  )
}
