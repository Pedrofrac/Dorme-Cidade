const functions = require('firebase-functions');
const admin = require('firebase-admin');
admin.initializeApp();

// Trigger quando qualquer jogador muda o campo 'pronto' para true
exports.onPlayerReady = functions.database
  .ref('/salas/{codigo}/jogadores/{uid}/pronto')
  .onUpdate(async (change, context) => {
    const { codigo } = context.params;
    const before = change.before.val();
    const after = change.after.val();

    // Só prossegue se mudou de false para true
    if (!before && after) {
      const salaRef = admin.database().ref(`/salas/${codigo}/jogadores`);
      const snapshot = await salaRef.once('value');
      const jogadores = snapshot.val() || {};
      const total = Object.keys(jogadores).length;
      const prontos = Object.values(jogadores).filter(j => j.pronto).length;

      // Se todos estiverem prontos, espera 5 segundos e inicia o jogo
      if (prontos === total) {
        console.log(`Todos prontos na sala ${codigo}. Iniciando em 5s...`);
        await new Promise(resolve => setTimeout(resolve, 5000));

        // Pega config da sala
        const configSnap = await admin.database()
          .ref(`/salas/${codigo}/configuracao`)
          .once('value');
        const config = configSnap.val() || {};

        // Sorteia e distribui papéis
        const jogadoresIds = Object.keys(jogadores).sort(() => 0.5 - Math.random());
        const distribuicao = {};

        function atribuir(papel, quantidade) {
          for (let i = 0; i < quantidade && jogadoresIds.length > 0; i++) {
            const uid = jogadoresIds.shift();
            distribuicao[uid] = papel;
          }
        }

        atribuir('assassino', config.assassinos || 0);
        atribuir('medico',   config.medicos   || 0);
        atribuir('vidente',  config.videntes  || 0);
        // O restante vira vítima
        while (jogadoresIds.length > 0) {
          distribuicao[jogadoresIds.shift()] = 'vitima';
        }

        // Prepara updates: seta papel de cada um e altera estado
        const updates = {};
        Object.entries(distribuicao).forEach(([uid, papel]) => {
          updates[`/salas/${codigo}/jogadores/${uid}/papel`] = papel;
        });
        updates[`/salas/${codigo}/estado`] = 'jogando';

        // Aplica tudo de uma vez
        await admin.database().ref().update(updates);
        console.log(`Sala ${codigo} iniciou o jogo e distribuiu papéis.`);
      }
    }
  });
