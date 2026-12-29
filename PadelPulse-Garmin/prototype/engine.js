// Copia en JavaScript de source/ScoreEngine.mc, linea a linea (mismos nombres y orden).
// La usan tests/engine_test.js y el prototipo (prototype/index.html).
// Si cambias ScoreEngine.mc, cambia tambien esto.

const EV_NONE = 0, EV_POINT = 1, EV_GAME = 2, EV_TIEBREAK = 3, EV_MATCH = 4;

class ScoreEngine {
    constructor() { this.MAX_UNDO = 40; this.STATE_VERSION = 1; this.undoStack = []; this.reset(); }
    reset() {
        this.pts = [0, 0]; this.games = [0, 0]; this.tb = [0, 0];
        this.inTb = false; this.tbCount = 0; this.server = 0; this.winner = -1;
        this.startSec = 0; this.endSec = 0;
    }
    newMatch() { this.reset(); this.undoStack = []; this.save(); }
    isOver() { return this.winner >= 0; }
    canUndo() { return this.undoStack.length > 0; }
    addPoint(t, nowSec) {
        if (this.isOver()) return EV_NONE;
        this.pushUndo();
        if (this.startSec == 0) this.startSec = nowSec;
        const ev = this.inTb ? this.addTieBreakPoint(t) : this.addGamePoint(t);
        if (ev == EV_MATCH) this.endSec = nowSec;
        this.save();
        return ev;
    }
    addGamePoint(t) {
        const o = 1 - t;
        this.pts[t] += 1;
        if (this.pts[t] >= 4 && this.pts[t] - this.pts[o] >= 2) return this.winGame(t);
        if (this.pts[0] >= 3 && this.pts[0] == this.pts[1]) { this.pts[0] = 3; this.pts[1] = 3; }
        return EV_POINT;
    }
    winGame(t) {
        const o = 1 - t;
        this.games[t] += 1;
        this.pts = [0, 0];
        this.server = 1 - this.server;
        if (this.games[0] == 6 && this.games[1] == 6) { this.inTb = true; this.tb = [0, 0]; this.tbCount = 0; return EV_TIEBREAK; }
        if (this.games[t] >= 6 && this.games[t] - this.games[o] >= 2) { this.winner = t; return EV_MATCH; }
        return EV_GAME;
    }
    addTieBreakPoint(t) {
        const o = 1 - t;
        this.tb[t] += 1;
        this.tbCount += 1;
        if (this.tbCount % 2 == 1) this.server = 1 - this.server;
        if (this.tb[t] >= 7 && this.tb[t] - this.tb[o] >= 2) { this.games[t] += 1; this.winner = t; return EV_MATCH; }
        return EV_POINT;
    }
    toggleServer() { this.pushUndo(); this.server = 1 - this.server; this.save(); }
    snapshot() {
        return [this.STATE_VERSION, this.pts[0], this.pts[1], this.games[0], this.games[1], this.tb[0], this.tb[1],
            this.inTb ? 1 : 0, this.tbCount, this.server, this.winner, this.startSec, this.endSec];
    }
    restore(s) {
        if (!Array.isArray(s) || s.length < 13 || s[0] != this.STATE_VERSION) return false;
        this.pts = [s[1], s[2]]; this.games = [s[3], s[4]]; this.tb = [s[5], s[6]];
        this.inTb = s[7] == 1; this.tbCount = s[8]; this.server = s[9]; this.winner = s[10];
        this.startSec = s[11]; this.endSec = s[12];
        return true;
    }
    pushUndo() {
        this.undoStack.push(this.snapshot());
        if (this.undoStack.length > this.MAX_UNDO) this.undoStack = this.undoStack.slice(1);
    }
    undo() {
        const n = this.undoStack.length;
        if (n == 0) return false;
        this.restore(this.undoStack[n - 1]);
        this.undoStack = this.undoStack.slice(0, n - 1);
        this.save();
        return true;
    }
    pointText(t) {
        if (this.inTb) return String(this.tb[t]);
        const o = 1 - t, p = this.pts[t];
        if (p >= 3 && this.pts[o] >= 3) return p > this.pts[o] ? "AD" : "40";
        return ["0", "15", "30", "40"][p];
    }
    deuceState() {
        if (this.inTb || this.pts[0] < 3 || this.pts[1] < 3) return -1;
        if (this.pts[0] == this.pts[1]) return 2;
        return this.pts[0] > this.pts[1] ? 0 : 1;
    }
    isSetPoint(t) {
        if (this.isOver()) return false;
        const o = 1 - t;
        if (this.inTb) return this.tb[t] + 1 >= 7 && this.tb[t] + 1 - this.tb[o] >= 2;
        const winsGame = this.pts[t] >= 3 && this.pts[t] - this.pts[o] >= 1;
        if (!winsGame) return false;
        return this.games[t] + 1 >= 6 && this.games[t] + 1 - this.games[o] >= 2;
    }
    elapsed(nowSec) {
        if (this.startSec == 0) return 0;
        const end = this.endSec > 0 ? this.endSec : nowSec;
        const d = end - this.startSec;
        return d > 0 ? d : 0;
    }
    // Storage simulado (en el reloj es Application.Storage)
    save() { ScoreEngine.storage = { st: this.snapshot(), undo: JSON.parse(JSON.stringify(this.undoStack)) }; }
    load() {
        const s = ScoreEngine.storage && ScoreEngine.storage.st;
        if (Array.isArray(s) && this.restore(s)) {
            const u = ScoreEngine.storage.undo;
            this.undoStack = Array.isArray(u) ? u : [];
        }
    }
}

if (typeof module !== 'undefined') module.exports = { ScoreEngine, EV_NONE, EV_POINT, EV_GAME, EV_TIEBREAK, EV_MATCH };
