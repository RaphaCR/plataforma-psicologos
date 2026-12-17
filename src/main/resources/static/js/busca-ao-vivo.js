// Busca ao vivo: a lista de pacientes se atualiza enquanto o psicólogo digita.
// Sem JS o formulário continua funcionando: o Enter no campo envia a busca.
(() => {
    const form = document.querySelector('form.busca');
    const campo = form && form.querySelector('input[name="nome"]');
    const resultado = document.getElementById('resultado');
    if (!campo || !resultado) return;

    const ESPERA_MS = 250; // espera parar de digitar, para não pedir a cada tecla
    let timer = null;
    let pedido = null;     // pedido em andamento, para cancelar se o texto mudar de novo

    async function buscar() {
        pedido && pedido.abort();
        pedido = new AbortController();

        // Manda o formulário inteiro: nome digitado + filtro Ativos/Inativos.
        const url = new URL(form.action, location.href);
        url.search = new URLSearchParams(new FormData(form)).toString();

        try {
            const resposta = await fetch(url, { signal: pedido.signal, credentials: 'same-origin' });
            if (!resposta.ok) return;
            const pagina = new DOMParser().parseFromString(await resposta.text(), 'text/html');
            const novo = pagina.getElementById('resultado');
            if (novo) {
                manterOsQueJaEstavam(novo);
                resultado.replaceChildren(...novo.childNodes);
            }
            // O F5 e o botão voltar mantêm o que está digitado, sem empilhar histórico.
            history.replaceState(null, '', url.search ? url.pathname + url.search : url.pathname);
        } catch (erro) {
            if (erro.name !== 'AbortError') console.error('Falha na busca ao vivo');
        }
    }

    // Um item que continua no resultado (mesmo id) fica com o elemento atual da tela:
    // a ficha aberta, o filtro escolhido e o arquivo já selecionado não se perdem.
    function manterOsQueJaEstavam(novo) {
        novo.querySelectorAll('[id]').forEach(item => {
            const atual = document.getElementById(item.id);
            if (atual && resultado.contains(atual)) item.replaceWith(atual);
        });
    }

    // Digitando: espera parar. Trocando o filtro: busca na hora.
    form.addEventListener('input', e => {
        clearTimeout(timer);
        timer = setTimeout(buscar, e.target === campo ? ESPERA_MS : 0);
    });

    // O Enter não precisa recarregar a página: usa o mesmo caminho.
    form.addEventListener('submit', e => {
        e.preventDefault();
        clearTimeout(timer);
        buscar();
    });
})();
