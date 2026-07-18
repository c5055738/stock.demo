export default function SectionPanel({ action, children, className = "", description, title }) {
  const classes = ["section-panel", className].filter(Boolean).join(" ");

  return (
    <section className={classes}>
      {(title || description || action) && (
        <div className="section-panel-heading">
          <div>
            {title && <h2>{title}</h2>}
            {description && <p>{description}</p>}
          </div>
          {action && <div className="section-panel-action">{action}</div>}
        </div>
      )}
      {children}
    </section>
  );
}
