import { Database } from "lucide-react";

export default function ModuleEnPreparation({ titre, description, endpoint }) {
  return (
    <section className="module-placeholder">
      <div className="placeholder-icon">
        <Database size={32} aria-hidden="true" />
      </div>

      <h2>{titre}</h2>
      <p>{description}</p>

      <span className="endpoint-label">{endpoint}</span>
    </section>
  );
}
