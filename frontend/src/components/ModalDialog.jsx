import { useId, useLayoutEffect, useRef } from "react";
import { X } from "lucide-react";
import { bouclerFocus } from "../utils/focus";

export default function ModalDialog({
  titre,
  sousTitre,
  icone: Icone,
  variante = "default",
  taille = "md",
  bloque = false,
  ariaBusy = false,
  onClose,
  children,
}) {
  const titreId = useId();
  const sousTitreId = useId();
  const dialogRef = useRef(null);

  useLayoutEffect(() => {
    const dialog = dialogRef.current;
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    dialog.showModal();
    dialog.querySelector("[data-sf-initial-focus]")?.focus();

    return () => {
      dialog.close();
      document.body.style.overflow = prevOverflow;
    };
  }, []);

  return (
    <dialog
      ref={dialogRef}
      className={`sf-modal-dialog is-${taille} is-${variante}`}
      aria-labelledby={titreId}
      aria-describedby={sousTitre ? sousTitreId : undefined}
      aria-busy={ariaBusy || undefined}
      onCancel={(event) => {
        event.preventDefault();
        if (!bloque) onClose?.();
      }}
      onKeyDown={(event) => bouclerFocus(event, event.currentTarget)}
      onMouseDown={(event) => {
        if (event.target !== event.currentTarget || bloque) return;

        const { left, right, top, bottom } = event.currentTarget.getBoundingClientRect();
        if (
          event.clientX < left || event.clientX >= right ||
          event.clientY < top || event.clientY >= bottom
        ) {
          onClose?.();
        }
      }}
    >
      <div className="sf-modal-head">
        <div className="sf-modal-title-wrap">
          {Icone && (
            <span className={`sf-modal-icon is-${variante}`} aria-hidden="true">
              <Icone size={20} />
            </span>
          )}
          <div className="sf-modal-titles">
            <h3 id={titreId}>{titre}</h3>
            {sousTitre && <p id={sousTitreId}>{sousTitre}</p>}
          </div>
        </div>

        <button
          type="button"
          className="sf-modal-close"
          onClick={onClose}
          disabled={bloque}
          aria-label="Fermer la fenêtre"
        >
          <X size={18} aria-hidden="true" />
        </button>
      </div>

      <div className="sf-modal-body">{children}</div>
    </dialog>
  );
}
