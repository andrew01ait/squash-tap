const bounds = Object.freeze({
  avgBpm: [1,300], minBpm: [1,300], maxBpm: [1,300],
  steps: [0,1000000], kcal: [0,100000], activeSeconds: [1,86400],
});
export const intensityLevels = Object.freeze(['below','typical','above']);
export const LIVE_INTENSITY_MAX_AGE_MS = 15_000;
const object = value => Boolean(value && typeof value === 'object' && !Array.isArray(value));
const inRange = (value,min,max) => Number.isFinite(value) && value>=min && value<=max;

/** Optional private summaries cannot prevent an otherwise valid journal opening. */
export function vitalsFromSnapshot(value, rows) {
  const result = new Map();
  if (!object(value)) return result;
  for (const row of rows) {
    if (!Object.hasOwn(value,row[1])) continue;
    const raw = value[row[1]], clean = {};
    if (!object(raw)) continue;
    for (const [field,[min,max]] of Object.entries(bounds)) {
      if (Object.hasOwn(raw,field) && inRange(raw[field],min,max)
          && (field !== 'steps' || Number.isSafeInteger(raw[field]))) clean[field]=raw[field];
    }
    const {avgBpm,minBpm,maxBpm} = clean;
    if (minBpm>maxBpm || avgBpm<minBpm || avgBpm>maxBpm) {
      delete clean.avgBpm; delete clean.minBpm; delete clean.maxBpm;
    }
    if (intensityLevels.includes(raw.intensity)) clean.intensity=raw.intensity;
    if (Object.keys(clean).some(field=>field!=='activeSeconds')) result.set(row[1],clean);
  }
  return result;
}

/** Never use the score frame's update time to validate a sensor reading. */
export function freshLiveIntensity(frame, now=Date.now()) {
  const hint = frame?.vitalIntensity;
  if (frame?.phase!=='playing' || !object(hint)
      || Object.keys(hint).some(key=>key!=='level' && key!=='sampledAtMs')
      || !intensityLevels.includes(hint.level) || !Number.isSafeInteger(hint.sampledAtMs)
      || !Number.isFinite(now) || hint.sampledAtMs<=0 || hint.sampledAtMs>now
      || now-hint.sampledAtMs>=LIVE_INTENSITY_MAX_AGE_MS) return null;
  return {level:hint.level, expiresAtMs:hint.sampledAtMs+LIVE_INTENSITY_MAX_AGE_MS};
}
