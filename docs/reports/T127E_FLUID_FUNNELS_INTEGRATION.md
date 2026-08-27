# T127E fluid funnels integration

The six exact legacy funnel IDs are now concrete host-facing blocks. They resolve only
`FluidFunnelHost`, starting with the measuring pot's top face, and do not expose a
generic capability. Eligibility is evaluated before opening the target session. The
measuring pot records the opening snapshot for exact compensation when the item-side
transaction fails. Full containers require all-or-nothing target acceptance; partial
transfer remains limited to a one-item mutable handler.
