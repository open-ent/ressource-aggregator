import { fireEvent, render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";

import { ModalExplorer } from "./ModalExplorer";

const handleSavePreference = vi.fn();
const setIsOpen = vi.fn();

vi.mock("~/hooks/useOnboardingModal", () => ({
  useOnboardingModal: () => ({
    isOpen: true,
    isOnboarding: true,
    setIsOpen,
    handleSavePreference,
  }),
}));
vi.mock("react-i18next", () => ({ useTranslation: () => ({ t: (k: string) => k }) }));
vi.mock("react-dom", async (importOriginal) => ({
  ...(await importOriginal<typeof import("react-dom")>()),
  createPortal: (node: unknown) => node,
}));
vi.mock("swiper/react", () => ({
  Swiper: ({ children }: { children: unknown }) => <div>{children as never}</div>,
  SwiperSlide: ({ children }: { children: unknown }) => <div>{children as never}</div>,
}));
vi.mock("swiper/modules", () => ({ Pagination: {} }));
vi.mock("@open-ent/react", () => {
  const Modal = ({ children }: { children: unknown }) => <div>{children as never}</div>;
  Modal.Header = ({ children, onModalClose }: { children: unknown; onModalClose: () => void }) => (
    <div>
      {children as never}
      <button aria-label="croix" onClick={onModalClose} />
    </div>
  );
  Modal.Body = ({ children }: { children: unknown }) => <div>{children as never}</div>;
  Modal.Footer = ({ children }: { children: unknown }) => <div>{children as never}</div>;
  return {
    Modal,
    Image: () => null,
    Button: ({ children, onClick }: { children: unknown; onClick?: () => void }) => (
      <button onClick={onClick}>{children as never}</button>
    ),
    Checkbox: ({ label, checked, onChange }: { label: string; checked: boolean; onChange: () => void }) => (
      <label>
        <input type="checkbox" checked={checked} onChange={onChange} />
        {label}
      </label>
    ),
  };
});

describe("ModalExplorer — Ne plus afficher", () => {
  beforeEach(() => {
    handleSavePreference.mockClear();
    setIsOpen.mockClear();
  });

  it("« Plus tard » sans case cochée ferme sans enregistrer la préférence", () => {
    render(<ModalExplorer />);
    fireEvent.click(screen.getByText("mediacentre.modal.explorer.trash.later"));
    expect(setIsOpen).toHaveBeenCalledWith(false);
    expect(handleSavePreference).not.toHaveBeenCalled();
  });

  it("« Plus tard » avec la case cochée enregistre la préférence (plus de fenêtre au prochain accès)", () => {
    render(<ModalExplorer />);
    fireEvent.click(screen.getByLabelText("mediacentre.modal.explorer.never"));
    fireEvent.click(screen.getByText("mediacentre.modal.explorer.trash.later"));
    expect(handleSavePreference).toHaveBeenCalledTimes(1);
  });

  it("la croix avec la case cochée enregistre aussi la préférence", () => {
    render(<ModalExplorer />);
    fireEvent.click(screen.getByLabelText("mediacentre.modal.explorer.never"));
    fireEvent.click(screen.getByLabelText("croix"));
    expect(handleSavePreference).toHaveBeenCalledTimes(1);
  });
});
