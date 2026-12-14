import React, { useEffect, useRef } from "react";

import "./Sidebar.scss";
import BookmarkIcon from "@mui/icons-material/Bookmark";
import HomeIcon from "@mui/icons-material/Home";
import LaptopIcon from "@mui/icons-material/Laptop";
import SchoolIcon from "@mui/icons-material/School";
import SettingsIcon from "@mui/icons-material/Settings";
import { useUser } from "@open-ent/react";
import StarIcon from "@mui/icons-material/Star";
import { useTranslation } from "react-i18next";
import { useLocation, useNavigate } from "react-router-dom";

import { adminTabsFor } from "~/utils/adminAccess.util";

import { SidebarIcon } from "../sidebar-icon/SidebarIcon";

interface SidebarProps {
  sidebarOpen: boolean;
  toggleSidebar: () => void;
}

export const Sidebar: React.FC<SidebarProps> = ({
  sidebarOpen,
  toggleSidebar,
}) => {
  const navigate = useNavigate();
  const location = useLocation();
  const { t } = useTranslation("mediacentre");
  const sidebarRef = useRef<HTMLDivElement>(null);
  const { user } = useUser();
  // Administration du médiacentre : réservée au super-administrateur.
  // Le super-administrateur et le chef d'établissement (ADMIN_LOCAL) ont une entrée d'administration.
  const canAdmin = adminTabsFor(user?.functions as Record<string, unknown> | undefined).length > 0;

  useEffect(() => {
    const handleOutsideClick = (event: MouseEvent) => {
      if (
        sidebarRef.current &&
        !sidebarRef.current.contains(event.target as Node) &&
        sidebarOpen
      ) {
        toggleSidebar();
      }
    };
    document.addEventListener("mousedown", handleOutsideClick);

    return () => {
      document.removeEventListener("mousedown", handleOutsideClick);
    };
  });

  return (
    <div className={`sidebar ${sidebarOpen ? "open" : ""}`} ref={sidebarRef}>
      <div className="icons-container">
        <SidebarIcon
          action={() => navigate("/")}
          icon={<HomeIcon />}
          name={`${t("mediacentre.sidebar.home")}`}
          selected={location.pathname === "/"}
        />
        <SidebarIcon
          action={() => navigate("/favorites")}
          icon={<StarIcon />}
          name={`${t("mediacentre.sidebar.favorite")}`}
          selected={location.pathname === "/favorites"}
        />
        <SidebarIcon
          action={() => navigate("/textbook")}
          icon={<SchoolIcon />}
          name={`${t("mediacentre.sidebar.textbooks")}`}
          selected={location.pathname === "/textbook"}
        />
        <SidebarIcon
          action={() => navigate("/resources")}
          icon={<LaptopIcon />}
          name={`${t("mediacentre.sidebar.resources")}`}
          selected={location.pathname === "/resources"}
        />
        <SidebarIcon
          action={() => {
            navigate("/signets");
          }}
          icon={<BookmarkIcon />}
          name={`${t("mediacentre.sidebar.signets")}`}
          selected={location.pathname === "/signets"}
        />
        {canAdmin && (
          <SidebarIcon
            action={() => navigate("/admin")}
            icon={<SettingsIcon />}
            name={`${t("mediacentre.sidebar.admin")}`}
            selected={location.pathname === "/admin"}
          />
        )}
      </div>
    </div>
  );
};
