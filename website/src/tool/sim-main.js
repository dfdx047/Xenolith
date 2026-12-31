// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (c) 2026 DFD (dfdx047)
// Additional terms under AGPLv3 Section 7(b) apply to DFD (dfdx047) contributions; see NOTICE.

// Liga o simulador: as regras do formato de configuração (as mesmas do build do site) ficam
// disponíveis para os scripts do protótipo, e só então ele começa.
import * as shape from './config-shape.js';

window.XDR_TOML = shape;
// boot() vem de core.js (scripts clássicos, já carregados quando este módulo roda)
window.boot();
