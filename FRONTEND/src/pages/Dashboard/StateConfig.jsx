import React from "react"
import EventAvailableIcon from "@mui/icons-material/EventAvailable"
import HistoryIcon from "@mui/icons-material/History"
import TrendingUpIcon from "@mui/icons-material/TrendingUp"
import { LibraryBooks } from "@mui/icons-material"

export const statsConfig = ({ myLoans, reservations }) => [
  {
    id: "loans",
    title: "Current Loans",
    subtitle: "Books you're reading",
    value: myLoans.length,
    icon: <LibraryBooks sx={{ fontSize: 32, color: "#347f85" }} />,
    bgColor: "bg-indigo-100",
    textColor: "text-indigo-600",
  },
  {
    id: "reservations",
    title: "Reservations",
    subtitle: "Books on hold",
    value: reservations?.length || 0,
    icon: <EventAvailableIcon sx={{ fontSize: 32, color: "#ee00ff" }} />,
    bgColor: "bg-purple-100",
    textColor: "text-purple-600",
  },
]