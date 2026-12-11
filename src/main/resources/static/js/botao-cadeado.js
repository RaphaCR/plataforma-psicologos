// Botão "Salvar" com cadeado animado (adaptado do "Padlock save", designbookmark.com).
// Ao clicar: o rótulo rola para "Salvando", o cadeado treme e a argola desce e trava ("click").
// Aí o rótulo vira "Salvo" e o formulário é enviado de verdade.
// Se o servidor devolveu erro de validação, a argola desce, erra a trava, volta e o
// cadeado chacoalha com "Não salvou".
(() => {
    const { S, tune, step, clamp, after } = Mola;

    const btn = document.getElementById('salvar');
    if (!btn) return;
    const form = btn.form;
    const cadeado = document.getElementById('cadeado');
    const argola = document.getElementById('argola');
    const corpo = document.getElementById('corpo');
    const rotuloEl = document.getElementById('rotulo');
    const leitor = document.getElementById('leitor');
    rotuloEl.textContent = ''; // o texto fixo só vale se o JS não carregar

    // Molas (rigidez, amortecimento) iguais às do tokens.css do componente original.
    const T = { soft: [260, 24], pop: [520, 16], fade: [420, 32] };
    const ABERTO = -4; // argola levantada, em px

    // Rótulo que rola: a palavra velha sobe e some, a nova sobe de baixo.
    function rolo(el, h) {
        let itens = [], atual = null;
        return {
            set(palavra, classe = '') {
                if (palavra === atual) return;
                itens.forEach(o => {
                    if (!o.morto) { tune(o.y, 680, 42); tune(o.o, 680, 52); }
                    o.y.t = -h; o.o.t = 0; o.morto = true;
                });
                const sp = document.createElement('span');
                sp.textContent = palavra;
                if (classe) sp.className = classe;
                el.appendChild(sp);
                const o = { el: sp, y: S(atual == null ? 0 : h), o: S(atual == null ? 1 : 0) };
                tune(o.y, ...T.fade); tune(o.o, ...T.fade);
                o.y.t = 0; o.o.t = 1;
                itens.push(o);
                atual = palavra;
                LW.t = sp.offsetWidth;
                if (!LW.x) LW.x = LW.t;
            },
            step(dt) {
                itens.forEach(o => { step(o.y, dt); step(o.o, dt); });
                itens = itens.filter(o => {
                    if (o.morto && o.o.x < .02) { o.el.remove(); return false; }
                    return true;
                });
            },
            render() {
                itens.forEach(o => {
                    o.el.style.transform = `translateY(${o.y.x.toFixed(2)}px)`;
                    const v = clamp(o.o.x, 0, 1);
                    o.el.style.opacity = v.toFixed(3);
                    o.el.style.filter = v > .98 ? '' : `blur(${((1 - v) * 2).toFixed(2)}px)`;
                });
            },
        };
    }

    const LW = S(0); tune(LW, ...T.soft);         // largura do rótulo
    const rotulo = rolo(rotuloEl, 20);

    const SY = S(ABERTO); tune(SY, ...T.soft);    // altura da argola
    const BP = S(1); tune(BP, ...T.pop);          // corpo "estufa" no click
    const SW = S(0); tune(SW, 420, 5);            // chacoalho do cadeado, em graus
    const SX = S(0); tune(SX, 700, 12);           // tremida do botão, em px
    const LS = S(1); tune(LS, ...T.pop);          // cadeado cresce um pouco no momento
    let fase = 'parado', relogio = 0, tremor = 0;

    function rotular(texto, falhou = false) {
        rotulo.set(texto, falhou ? 'falhou' : '');
        btn.setAttribute('aria-label', texto);
        leitor.textContent = texto;
    }

    // falhou = true: encena o erro; false: encena o sucesso e envia o formulário.
    function salvar(falhou) {
        if (fase !== 'parado') return; // clique no meio da animação é ignorado: evita envio duplo
        fase = 'salvando'; tremor = 0; rotular('Salvando'); LS.t = 1.14;
        after(.5, () => {
            fase = 'descendo'; tune(SY, 1300, 30); SY.t = falhou ? -.6 : 0;
            after(.07, falhou ? travou : clicou);
        });
    }
    function clicou() {
        fase = 'feito'; BP.x = 1.16; BP.v = 0; LS.t = 1;
        btn.animate([{ scale: '1' }, { scale: '.97' }, { scale: '1' }],
            { duration: 260, easing: 'cubic-bezier(.23,1,.32,1)' });
        rotular('Salvo');
        after(.6, () => form.submit()); // tempo de ver o "Salvo" antes da página trocar
    }
    function travou() {
        fase = 'feito'; tune(SY, 520, 14); SY.t = ABERTO; // erra a trava e volta
        SW.v = 260; SX.v = 160; LS.t = 1;                  // chacoalha
        after(.16, () => { SW.v -= 220; });
        rotular('Não salvou', true);
        after(1.9, reabrir);
    }
    function reabrir() {
        tune(SY, ...T.soft); SY.t = ABERTO; LS.t = 1; BP.t = 1;
        rotular('Salvar');
        after(.35, () => { fase = 'parado'; });
    }

    // Enter num campo também passa por aqui: o envio real só acontece depois da animação.
    form.addEventListener('submit', e => {
        e.preventDefault();
        salvar(false);
    });

    // Voltar pelo botão do navegador pode restaurar a página parada em "Salvo".
    addEventListener('pageshow', e => { if (e.persisted) { fase = 'feito'; reabrir(); } });

    // Efeito de apertar o botão.
    const suave = 'cubic-bezier(.23,1,.32,1)';
    btn.addEventListener('pointerdown', () => {
        btn._pa && btn._pa.cancel();
        btn._pa = btn.animate([{ scale: '1' }, { scale: '.97' }], { duration: 120, easing: suave, fill: 'forwards' });
        const solta = () => {
            removeEventListener('pointerup', solta); removeEventListener('pointercancel', solta);
            btn._pa && btn._pa.cancel();
            btn._pa = btn.animate([{ scale: '.97' }, { scale: '1' }], { duration: 220, easing: suave });
        };
        addEventListener('pointerup', solta); addEventListener('pointercancel', solta);
    });

    Mola.register({
        frame(dt) {
            relogio += dt; tremor += dt;
            [SY, BP, SW, SX, LS, LW].forEach(s => step(s, dt));
            rotulo.step(dt);
        },
        render() {
            const treme = fase === 'salvando' ? Math.sin(tremor * 70) * .35 * Math.min(1, tremor * 4) : 0;
            argola.style.transform = `translateY(${(SY.x + treme).toFixed(2)}px)`;
            corpo.style.transform = `scale(${BP.x.toFixed(4)})`;
            cadeado.style.transformOrigin = '50% 30%';
            cadeado.style.transform = `rotate(${SW.x.toFixed(2)}deg) scale(${LS.x.toFixed(4)})`;
            btn.style.transform = `translateX(${SX.x.toFixed(2)}px)`;
            rotuloEl.style.width = LW.x.toFixed(2) + 'px';
            rotulo.render();
        },
    });

    rotular('Salvar');

    // O servidor devolveu a página com erros de validação: encena a falha.
    if ([...document.querySelectorAll('.erro')].some(el => el.textContent.trim() !== '')) {
        after(.4, () => salvar(true));
    }
})();
