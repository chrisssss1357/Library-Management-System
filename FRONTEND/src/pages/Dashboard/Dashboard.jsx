import React, { useState, useEffect } from "react";

import {
  Card,
  CardContent,
  Button,
  Chip,
  LinearProgress,
  Tab,
  Tabs,
  Box,
  Avatar,
} from "@mui/material";
import LibraryBooksIcon from "@mui/icons-material/LibraryBooks";
import EventAvailableIcon from "@mui/icons-material/EventAvailable";
import HistoryIcon from "@mui/icons-material/History";
import TrendingUpIcon from "@mui/icons-material/TrendingUp";
import AccessTimeIcon from "@mui/icons-material/AccessTime";
import CheckCircleIcon from "@mui/icons-material/CheckCircle";
import WarningIcon from "@mui/icons-material/Warning";
import AutoAwesomeIcon from "@mui/icons-material/AutoAwesome";

import { useDispatch } from "react-redux";

import { fetchMyBookLoans } from "../../store/features/bookLoans/bookLoanThunk";
import CurrentLoans from "./CurrentLoans";
import { useSelector } from "react-redux";
import Reservation from "./Reservation";
import ReadingHistory from "./ReadingHistory";
import Recommandation from "./Recommandation";
import { statsConfig } from "./StateConfig";
import StatsCard from "./StateCard";

const Dashboard = () => {
  const [activeTab, setActiveTab] = useState(0);
  const dispatch = useDispatch();
  const { auth } = useSelector((store) => store);
  const { myLoans } = useSelector((store) => store.bookLoans);
  const { reservations } = useSelector((store) => store.reservations);

  const loadLoans = () => {
    const status = null;
    dispatch(
      fetchMyBookLoans({
        status,
        page: 0,
        size: 20,
      })
    );
  };

  useEffect(() => {
    loadLoans();
  }, [auth.user]);

  const statsData = statsConfig({ myLoans, reservations });
  return (
  
      <div className="min-h-screen bg-gradient-to-br from-indigo-50 via-white to-purple-500 py-8">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          {/* Header */}
          <div className="mb-8 animate-fade-in-up">
            <h1 className="text-4xl font-bold text-gray-900 mb-2">
              My{" "}
              <span className="bg-gradient-to-r from-indigo-600 to-purple-600 bg-clip-text text-transparent">
                Dashboard
              </span>
            </h1>
          </div>

          {/* Stats Cards */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6 mb-8 animate-fade-in-up animation-delay-200">
            {/* Current Loans */}
            {statsData.map((item) => (
              <StatsCard
                key={item.id}
                icon={item.icon}
                value={item.value}
                title={item.title}
                subtitle={item.subtitle}
                bgColor={item.bgColor}
                textColor={item.textColor}
              />
            ))}
          </div>

          {/* Tabs Section */}
          <div className="bg-white rounded-2xl shadow-xl overflow-hidden animate-fade-in-up animation-delay-600">
            <Box sx={{ borderBottom: 1, borderColor: "divider" }}>
              <Tabs
                value={activeTab}
                onChange={(e, newValue) => setActiveTab(newValue)}
                sx={{
                  "& .MuiTab-root": {
                    textTransform: "none",
                    fontSize: "1rem",
                    fontWeight: 600,
                  },
                  "& .Mui-selected": {
                    color: "#347f85",
                  },
                  "& .MuiTabs-indicator": {
                    backgroundColor: "#347f85",
                  },
                }}
              >
                <Tab label="Current Loans" />
                <Tab label="Reservations" />
                <Tab label="Reading History" />
                <Tab label="Recommendations" />
              </Tabs>
            </Box>

            {/* Current Loans Tab */}
            {activeTab === 0 && <CurrentLoans />}

            {/* Reservations Tab */}
            {activeTab === 1 && <Reservation />}

            {/* Reading History Tab */}
            {activeTab === 2 && <ReadingHistory />}

            {/* Recommendations Tab */}
            {activeTab === 3 && <Recommandation />}
          </div>
        </div>
      </div>
  
  );
};

export default Dashboard;