// Filtra por situação e, ao clicar no título "Data", inverte a ordem das sessões de uma ficha.
(() => {
    // Escuta o documento inteiro porque a busca ao vivo troca as fichas.
    document.addEventListener('click', e => {
        const botao = e.target.closest('[data-filtro], [data-ordenar]');
        if (!botao) return;
        const secao = botao.closest('section');
        const linhas = [...secao.querySelectorAll('tr[data-sessao]')];

        if (botao.matches('[data-ordenar]')) {
            const corpo = linhas[0].parentElement;
            linhas.reverse().forEach(linha => corpo.appendChild(linha));
            // ▼ mais recentes primeiro (padrão), ▲ mais antigas primeiro.
            const titulo = botao.closest('th');
            const crescente = titulo.getAttribute('aria-sort') !== 'ascending';
            titulo.setAttribute('aria-sort', crescente ? 'ascending' : 'descending');
            botao.querySelector('.seta').textContent = crescente ? '▲' : '▼';
            return;
        }

        secao.querySelectorAll('[data-filtro]')
            .forEach(outro => outro.setAttribute('aria-pressed', String(outro === botao)));
        const filtro = botao.dataset.filtro;
        linhas.forEach(linha => {
            linha.hidden = !(filtro === 'todas'
                || (filtro === 'pendentes' ? linha.dataset.pendente === 'true' : linha.dataset.status === filtro));
        });
        secao.querySelector('.sem-resultado').hidden = linhas.some(linha => !linha.hidden);
    });
})();
