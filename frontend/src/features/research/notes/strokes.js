/**
 * 획 모양 계산. 펜은 필압에 따라 굵기가 바뀌는 채운 윤곽, 형광펜은 일정한 굵기의 선으로 그립니다.
 * 입력 점은 지나치게 촘촘하면 거르고(1px 미만), 곡선은 중간점을 잇는 2차 베지어로 부드럽게 만듭니다.
 *
 * @author 길태형
 * @version 1.0, 손글씨 필기 추가
 */

/** 필압이 없는 입력(마우스·일부 손가락)에 쓰는 기본 필압. */
export const DEFAULT_PRESSURE = 0.5;

/**
 * 장치가 준 필압을 0~1 로 맞춥니다. 펜이 아니거나 0 이면 기본값을 씁니다.
 *
 * @param {string} pointerType 포인터 종류
 * @param {number} pressure 장치 필압
 * @returns {number} 0~1 필압
 */
export function normalizePressure(pointerType, pressure) {
  if (pointerType !== "pen" || !(pressure > 0)) return DEFAULT_PRESSURE;
  return Math.min(1, Math.max(0.05, pressure));
}

/**
 * 직전 점과 가까우면(최소 거리 미만) 버리고, 필압은 직전 값과 섞어 떨림을 줄입니다.
 *
 * @param {number[][]} points 지금까지의 점
 * @param {number[]} point 새 점 [x, y, 필압]
 * @param {number} minDistance 최소 거리(px)
 * @returns {boolean} 점을 더했으면 true
 */
export function appendPoint(points, point, minDistance = 1) {
  const last = points.at(-1);
  if (last && Math.hypot(point[0] - last[0], point[1] - last[1]) < minDistance) return false;
  const pressure = last ? last[2] * 0.4 + point[2] * 0.6 : point[2];
  points.push([point[0], point[1], pressure]);
  return true;
}

const f = (n) => (Math.round(n * 10) / 10).toString();

/**
 * 점들을 잇는 부드러운 중심선(형광펜·지우개 표시용).
 *
 * @param {number[][]} points 화면 점
 * @returns {string} SVG path d
 */
export function centerlinePath(points) {
  if (points.length === 0) return "";
  if (points.length === 1) {
    const [x, y] = points[0];
    return `M${f(x)} ${f(y)}L${f(x + 0.1)} ${f(y)}`;
  }
  let d = `M${f(points[0][0])} ${f(points[0][1])}`;
  for (let i = 1; i < points.length - 1; i += 1) {
    const [x, y] = points[i];
    const [nx, ny] = points[i + 1];
    d += `Q${f(x)} ${f(y)} ${f((x + nx) / 2)} ${f((y + ny) / 2)}`;
  }
  const [lx, ly] = points.at(-1);
  return `${d}L${f(lx)} ${f(ly)}`;
}

/**
 * 필압으로 굵기가 바뀌는 펜 획의 채운 윤곽. 굵기 = 기본 굵기 × (0.3 + 1.4 × 필압) 이라 필압 0.5 면 기본 굵기입니다.
 *
 * @param {number[][]} points 화면 점 [x, y, 필압]
 * @param {number} width 화면 기준 기본 굵기(px)
 * @returns {string} SVG path d(채우기용)
 */
export function outlinePath(points, width) {
  if (points.length === 0) return "";
  const radius = (p) => (width * (0.3 + 1.4 * (p ?? DEFAULT_PRESSURE))) / 2;
  if (points.length === 1) {
    const [x, y, p] = points[0];
    const r = radius(p);
    return `M${f(x - r)} ${f(y)}a${f(r)} ${f(r)} 0 1 0 ${f(2 * r)} 0a${f(r)} ${f(r)} 0 1 0 ${f(-2 * r)} 0Z`;
  }
  const left = [];
  const right = [];
  for (let i = 0; i < points.length; i += 1) {
    const prev = points[Math.max(0, i - 1)];
    const next = points[Math.min(points.length - 1, i + 1)];
    let dx = next[0] - prev[0];
    let dy = next[1] - prev[1];
    const len = Math.hypot(dx, dy) || 1;
    dx /= len; dy /= len;
    const r = radius(points[i][2]);
    left.push([points[i][0] - dy * r, points[i][1] + dx * r]);
    right.push([points[i][0] + dy * r, points[i][1] - dx * r]);
  }
  const smooth = (pts) => {
    let d = "";
    for (let i = 1; i < pts.length - 1; i += 1) {
      d += `Q${f(pts[i][0])} ${f(pts[i][1])} ${f((pts[i][0] + pts[i + 1][0]) / 2)} ${f((pts[i][1] + pts[i + 1][1]) / 2)}`;
    }
    return `${d}L${f(pts.at(-1)[0])} ${f(pts.at(-1)[1])}`;
  };
  const end = points.at(-1);
  const start = points[0];
  const rEnd = radius(end[2]);
  const rStart = radius(start[2]);
  const back = [...right].reverse();
  return `M${f(left[0][0])} ${f(left[0][1])}${smooth(left)}`
    + `A${f(rEnd)} ${f(rEnd)} 0 0 0 ${f(back[0][0])} ${f(back[0][1])}${smooth(back)}`
    + `A${f(rStart)} ${f(rStart)} 0 0 0 ${f(left[0][0])} ${f(left[0][1])}Z`;
}

/**
 * 점에서 선분까지의 거리.
 *
 * @returns {number} 거리(px)
 */
export function distanceToSegment(px, py, ax, ay, bx, by) {
  const dx = bx - ax;
  const dy = by - ay;
  const lenSq = dx * dx + dy * dy;
  const t = lenSq === 0 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / lenSq));
  return Math.hypot(px - (ax + t * dx), py - (ay + t * dy));
}

/**
 * 지우개가 획에 닿았는지(획 중심선과의 거리가 반지름 + 획 반 굵기 이하).
 *
 * @param {number[][]} points 화면 점
 * @param {number} x 지우개 x
 * @param {number} y 지우개 y
 * @param {number} radius 닿는 거리(px)
 * @returns {boolean} 닿았으면 true
 */
export function hitStroke(points, x, y, radius) {
  if (points.length === 1) return Math.hypot(points[0][0] - x, points[0][1] - y) <= radius;
  for (let i = 1; i < points.length; i += 1) {
    if (distanceToSegment(x, y, points[i - 1][0], points[i - 1][1], points[i][0], points[i][1]) <= radius) return true;
  }
  return false;
}

/**
 * 이 입력으로 필기할지. 펜은 언제나, 마우스는 데스크톱용으로 허용, 손가락은 "손가락으로도 쓰기"를 켠 때만 씁니다.
 * 손바닥·손가락 터치를 무시하면 그 터치로는 평소처럼 스크롤됩니다.
 *
 * @param {string} pointerType 포인터 종류(pen, touch, mouse)
 * @param {boolean} allowTouch 손가락으로도 쓰기
 * @returns {boolean} 필기하면 true
 */
export function shouldDraw(pointerType, allowTouch) {
  if (pointerType === "pen" || pointerType === "mouse") return true;
  return pointerType === "touch" && allowTouch;
}
