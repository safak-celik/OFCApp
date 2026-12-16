const { test } = require("node:test");
const assert = require("node:assert/strict");
const { buildTeamEventNotification } = require("./team-event-notification");

test("calendar notification names its team and carries its exact destination", () => {
  const message = buildTeamEventNotification(" Team B ", "Training", "Morgen um 20:00 Uhr", "pt_common-gen5_42", "event-1", "TRAINING");
  assert.equal(message.notification.title, "Team B: Training");
  assert.equal(message.notification.body, "Morgen um 20:00 Uhr");
  assert.deepEqual(message.data, {
    type: "team_event_created",
    clubId: "pt_common-gen5_42",
    eventId: "event-1",
    eventType: "TRAINING",
    title: "Team B: Training",
    body: "Morgen um 20:00 Uhr",
  });
  assert.throws(() => buildTeamEventNotification("", "Training", "", "", "", ""));
});
