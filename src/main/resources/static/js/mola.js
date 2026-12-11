// Motor de molas (springs) do botão cadeado.
// Mesma física do componente "Padlock save" (designbookmark.com): cada valor anda em direção
// ao alvo `t` puxado por uma mola (rigidez k) e freado por um amortecimento (c).
window.Mola = (() => {
    // Quem pediu menos movimento no sistema recebe amortecimento crítico: chega sem quicar.
    const reduzir = matchMedia('(prefers-reduced-motion: reduce)').matches;

    const S = (x, k = 400, c = 30) => ({ x, v: 0, t: x, k, c });
    const tune = (s, k, c) => { s.k = k; s.c = reduzir ? 2 * Math.sqrt(k) : c; };
    const step = (s, dt) => {
        const a = -s.k * (s.x - s.t) - s.c * s.v;
        s.v += a * dt;
        s.x += s.v * dt;
    };
    const clamp = (v, a, b) => Math.max(a, Math.min(b, v));

    // Timers no tempo da simulação: rodam no mesmo relógio das molas.
    const timers = [];
    const after = (seg, fn) => { timers.push({ t: seg, fn }); };

    const comps = [];
    let ultimo = performance.now();
    function loop(agora) {
        const dt = Math.min((agora - ultimo) / 1000, 1 / 30);
        ultimo = agora;
        for (let i = timers.length - 1; i >= 0; i--) {
            if ((timers[i].t -= dt) <= 0) timers.splice(i, 1)[0].fn();
        }
        // 4 passos por quadro: molas rígidas ficam estáveis.
        for (let k = 0; k < 4; k++) comps.forEach(c => c.frame(dt / 4));
        comps.forEach(c => c.render());
        requestAnimationFrame(loop);
    }
    requestAnimationFrame(loop);

    return { S, tune, step, clamp, after, register: c => comps.push(c) };
})();
