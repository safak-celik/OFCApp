function buildTeamEventNotification(teamName, eventTypeLabel, timeLabel, teamId, eventId, eventType) {
  if (typeof teamName !== "string" || !teamName.trim()) throw new Error("Missing team name for calendar notification");
  const title = `${teamName.trim()}: ${eventTypeLabel}`;
  const body = timeLabel;
  return {
    notification: { title, body },
    data: { type: "team_event_created", clubId: teamId, eventId, eventType, title, body },
  };
}

module.exports = { buildTeamEventNotification };
