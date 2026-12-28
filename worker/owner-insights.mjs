/** Count valid links, not records of what was transferred or who opened a link. */
export async function keepScoreInsights(db) {
  const result = await db.prepare("SELECT COUNT(*) AS n FROM transfers WHERE expires_at > ?")
    .bind(Date.now()).first();
  return {
    title: "Konten und temporäre Links",
    cards: [
      {
        label: "Synchronisierte Konten",
        value: 0,
        description: "Keep Score hat keine Benutzerkonten und keine dauerhafte Gerätesynchronisierung.",
      },
      {
        label: "Gültige temporäre Handy-Links",
        value: Number(result.n),
        description: "Übertragungs- und Journal-Links, die weder abgelaufen noch beendet sind.",
      },
    ],
    note: "Momentaufnahme unabhängig vom gewählten Zeitraum. Links sind keine Nutzer:innen.",
  };
}
