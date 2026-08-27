# T127E fluid funnels integration

The six exact legacy funnel IDs are now concrete host-facing blocks. They resolve only
`FluidFunnelHost`, starting with the measuring pot's top face, and do not expose a
generic capability. Eligibility is evaluated before opening the target session. The
measuring pot records the opening snapshot for exact compensation when the item-side
transaction fails. An isolated preview mutates no world state and proves output inventory
capacity before target execution. Full containers require all-or-nothing target acceptance;
partial transfer remains limited to a one-item mutable handler. Registered-world tests cover
top-face placement, phase/acid rejection before host mutation, capability absence and
single/stacked/full-inventory/creative player paths.
