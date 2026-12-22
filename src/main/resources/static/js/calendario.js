// Troca o calendário do navegador por um no visual do sistema, em todo campo date e datetime-local.
// O <input> continua o mesmo: digitar, validar e enviar o formulário não mudam.
(() => {
    const MESES = ['Janeiro', 'Fevereiro', 'Março', 'Abril', 'Maio', 'Junho', 'Julho', 'Agosto',
        'Setembro', 'Outubro', 'Novembro', 'Dezembro'];
    const DIAS = ['domingo', 'segunda', 'terça', 'quarta', 'quinta', 'sexta', 'sábado'];
    const SEMANAS_NA_GRADE = 6;
    const ANOS_POR_PAGINA = 20;
    const PASSO_MINUTOS = 5;
    const HORA_SUGERIDA = '09:00';
    const MARGEM = 8;

    // Navegador antigo ou tela de toque: o seletor do próprio aparelho é melhor.
    if (!HTMLElement.prototype.showPopover || matchMedia('(pointer: coarse)').matches) return;

    const doisDigitos = n => String(n).padStart(2, '0');
    // Monta o texto na mão: toISOString() converte para UTC e pode mudar o dia.
    const paraTexto = d => `${String(d.getFullYear()).padStart(4, '0')}-${doisDigitos(d.getMonth() + 1)}-${doisDigitos(d.getDate())}`;
    const somarDias = (d, n) => new Date(d.getFullYear(), d.getMonth(), d.getDate() + n);
    // 31/01 + 1 mês = 28/02, e não 03/03.
    const somarMeses = (d, n) => {
        const ultimoDia = new Date(d.getFullYear(), d.getMonth() + n + 1, 0).getDate();
        return new Date(d.getFullYear(), d.getMonth() + n, Math.min(d.getDate(), ultimoDia));
    };

    function criar(tag, classe, texto) {
        const el = document.createElement(tag);
        if (classe) el.className = classe;
        if (texto !== undefined) el.textContent = texto;
        if (tag === 'button') el.type = 'button';
        return el;
    }

    function botao(classe, texto, aoClicar, rotulo) {
        const el = criar('button', classe, texto);
        if (rotulo) el.setAttribute('aria-label', rotulo);
        el.addEventListener('click', aoClicar);
        return el;
    }

    function instalar(input) {
        const comHora = input.type === 'datetime-local';
        const campo = criar('span', 'campo-data');
        input.replaceWith(campo);

        const painel = criar('div', 'calendario');
        painel.popover = 'auto'; // fecha no Esc e no clique fora, e nunca é cortado pelo cartão
        painel.setAttribute('role', 'dialog');
        painel.setAttribute('aria-label', comHora ? 'Escolher data e hora' : 'Escolher data');

        const abrir = criar('button', 'campo-data-abrir');
        abrir.setAttribute('aria-label', painel.getAttribute('aria-label'));
        abrir.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 6h14v14H5zM5 10h14M9 3v4M15 3v4"/></svg>';
        abrir.popoverTargetElement = painel;
        campo.append(input, abrir, painel);

        let foco = new Date(); // dia em destaque para o teclado; define o mês mostrado
        let escolhendoAno = false;

        const partes = () => {
            const [data = '', hora = ''] = input.value.split('T');
            return { data, hora: hora.slice(0, 5) };
        };

        function gravar(data, hora) {
            input.value = data && comHora ? `${data}T${hora || HORA_SUGERIDA}` : data;
            input.dispatchEvent(new Event('input', { bubbles: true }));
            input.dispatchEvent(new Event('change', { bubbles: true }));
        }

        function escolherDia(dia) {
            foco = dia;
            gravar(paraTexto(dia), partes().hora);
            if (comHora) {
                desenhar();
                focarDia();
            } else {
                painel.hidePopover();
            }
        }

        const focarDia = () => painel.querySelector('.calendario-dia[tabindex="0"]').focus();

        function navegar(passo) {
            foco = escolhendoAno ? somarMeses(foco, passo * ANOS_POR_PAGINA * 12) : somarMeses(foco, passo);
            desenhar();
            painel.querySelector(passo < 0 ? '[data-anterior]' : '[data-proximo]').focus();
        }

        function desenharCabecalho() {
            const cabecalho = criar('div', 'calendario-cabecalho');
            const anterior = botao('calendario-seta', '‹', () => navegar(-1), 'Anterior');
            const proximo = botao('calendario-seta', '›', () => navegar(1), 'Próximo');
            anterior.dataset.anterior = '';
            proximo.dataset.proximo = '';
            const titulo = botao('calendario-titulo', `${MESES[foco.getMonth()]} de ${foco.getFullYear()}`, () => {
                escolhendoAno = !escolhendoAno;
                desenhar();
                painel.querySelector('.calendario-titulo').focus();
            });
            titulo.title = 'Escolher o ano';
            titulo.setAttribute('aria-expanded', String(escolhendoAno));
            cabecalho.append(anterior, titulo, proximo);
            return cabecalho;
        }

        function desenharAnos() {
            const grade = criar('div', 'calendario-anos');
            const primeiro = Math.floor(foco.getFullYear() / ANOS_POR_PAGINA) * ANOS_POR_PAGINA;
            for (let ano = primeiro; ano < primeiro + ANOS_POR_PAGINA; ano++) {
                const el = botao('calendario-ano', ano, () => {
                    foco = somarMeses(foco, (ano - foco.getFullYear()) * 12);
                    escolhendoAno = false;
                    desenhar();
                    focarDia();
                });
                if (ano === foco.getFullYear()) el.setAttribute('aria-pressed', 'true');
                grade.append(el);
            }
            return grade;
        }

        function desenharDias() {
            const grade = criar('div', 'calendario-dias');
            DIAS.forEach(nome => {
                const el = criar('span', 'calendario-semana', nome[0].toUpperCase());
                el.setAttribute('aria-hidden', 'true');
                grade.append(el);
            });
            const escolhido = partes().data;
            const hoje = paraTexto(new Date());
            const primeiro = new Date(foco.getFullYear(), foco.getMonth(), 1);
            const inicio = somarDias(primeiro, -primeiro.getDay());
            for (let i = 0; i < SEMANAS_NA_GRADE * DIAS.length; i++) {
                const dia = somarDias(inicio, i);
                const texto = paraTexto(dia);
                const el = botao('calendario-dia', dia.getDate(), () => escolherDia(dia),
                    `${DIAS[dia.getDay()]}, ${dia.getDate()} de ${MESES[dia.getMonth()].toLowerCase()} de ${dia.getFullYear()}`);
                el.classList.toggle('fora', dia.getMonth() !== foco.getMonth());
                el.classList.toggle('hoje', texto === hoje);
                el.setAttribute('aria-pressed', String(texto === escolhido));
                // Só um dia entra na ordem do Tab; as setas andam entre os outros.
                el.tabIndex = texto === paraTexto(foco) ? 0 : -1;
                grade.append(el);
            }
            grade.addEventListener('keydown', e => {
                const novo = {
                    ArrowLeft: () => somarDias(foco, -1),
                    ArrowRight: () => somarDias(foco, 1),
                    ArrowUp: () => somarDias(foco, -7),
                    ArrowDown: () => somarDias(foco, 7),
                    PageUp: () => somarMeses(foco, -1),
                    PageDown: () => somarMeses(foco, 1)
                }[e.key];
                if (!novo) return;
                e.preventDefault(); // senão a página rola junto
                foco = novo();
                desenhar();
                focarDia();
            });
            return grade;
        }

        function desenharColuna(rotulo, quantidade, passo, atual, aoEscolher) {
            const coluna = criar('div', 'calendario-coluna');
            coluna.setAttribute('role', 'group');
            coluna.setAttribute('aria-label', rotulo);
            for (let n = 0; n < quantidade; n += passo) {
                const valor = doisDigitos(n);
                const el = botao('calendario-hora', valor, () => {
                    aoEscolher(valor);
                    coluna.querySelectorAll('button')
                        .forEach(outro => outro.setAttribute('aria-pressed', String(outro === el)));
                });
                el.setAttribute('aria-pressed', String(valor === atual));
                coluna.append(el);
            }
            return coluna;
        }

        function desenharHorario() {
            const [hora, minuto] = (partes().hora || HORA_SUGERIDA).split(':');
            const mudar = (h, m) => {
                const agora = partes();
                const [horaAtual, minutoAtual] = (agora.hora || HORA_SUGERIDA).split(':');
                gravar(agora.data || paraTexto(foco), `${h ?? horaAtual}:${m ?? minutoAtual}`);
            };
            const horario = criar('div', 'calendario-horario');
            horario.append(
                desenharColuna('Hora', 24, 1, hora, h => mudar(h, null)),
                desenharColuna('Minutos', 60, PASSO_MINUTOS, minuto, m => mudar(null, m)));
            return horario;
        }

        function desenharRodape() {
            const rodape = criar('div', 'calendario-rodape');
            if (!input.required) {
                rodape.append(botao('link', 'Limpar', () => {
                    gravar('');
                    painel.hidePopover();
                }));
            }
            rodape.append(botao('link', 'Hoje', () => {
                escolhendoAno = false;
                escolherDia(somarDias(new Date(), 0));
            }));
            if (comHora) rodape.append(botao('botao', 'Pronto', () => painel.hidePopover()));
            return rodape;
        }

        function desenhar() {
            const corpo = criar('div', 'calendario-corpo');
            const datas = criar('div');
            datas.append(desenharCabecalho(), escolhendoAno ? desenharAnos() : desenharDias());
            corpo.append(datas);
            if (comHora) corpo.append(desenharHorario());
            painel.replaceChildren(corpo, desenharRodape());
            // Deixa a hora escolhida à vista, sem rolar a página.
            painel.querySelectorAll('.calendario-coluna').forEach(coluna => {
                const atual = coluna.querySelector('[aria-pressed="true"]');
                if (atual) coluna.scrollTop = atual.offsetTop - (coluna.clientHeight - atual.offsetHeight) / 2;
            });
        }

        // Embaixo do campo; se não couber, em cima. Nunca para fora da tela.
        function posicionar() {
            const alvo = campo.getBoundingClientRect();
            const { offsetWidth: largura, offsetHeight: altura } = painel;
            const cabeEmbaixo = alvo.bottom + MARGEM + altura <= innerHeight;
            const topo = cabeEmbaixo ? alvo.bottom + MARGEM : alvo.top - MARGEM - altura;
            painel.style.top = `${Math.max(MARGEM, Math.min(topo, innerHeight - altura - MARGEM))}px`;
            painel.style.left = `${Math.max(MARGEM, Math.min(alvo.left, innerWidth - largura - MARGEM))}px`;
        }

        painel.addEventListener('beforetoggle', e => {
            if (e.newState !== 'open') return;
            const { data } = partes();
            foco = data ? new Date(`${data}T00:00`) : somarDias(new Date(), 0);
            escolhendoAno = false;
            painel.style.visibility = 'hidden'; // só aparece depois de posicionado
        });
        painel.addEventListener('toggle', e => {
            if (e.newState !== 'open') return;
            desenhar();
            posicionar();
            painel.style.visibility = '';
            focarDia();
        });
        // O painel é fixo na tela: se a página rolar, ele ficaria longe do campo.
        const fechar = () => { if (painel.matches(':popover-open')) painel.hidePopover(); };
        addEventListener('resize', fechar);
        document.addEventListener('scroll', e => { if (!painel.contains(e.target)) fechar(); }, true);
    }

    document.querySelectorAll('input[type="date"], input[type="datetime-local"]').forEach(instalar);
})();
