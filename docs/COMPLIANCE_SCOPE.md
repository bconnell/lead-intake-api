# Privacy and deployment scope

This unauthenticated API is a loopback-only portfolio application by default. Use fictional lead records for demonstrations and tests. It is not a production service or a legal certification.

| Obligation | Disposition |
| --- | --- |
| Contact data | Name, email and optional telephone number are personal information when real. Do not use actual lead records in public demos, logs, commits, fixtures or CI. An authorized deployment must identify lawful collection, purpose, access, retention, deletion, backup handling and applicable notice/rights requirements. |
| Authentication and authorization | External deployment requires a verified authenticated and authorized gateway, explicit network restrictions, appropriate limits and safe transport. A loopback bind is not protection from other local users or processes. The API deliberately contains no account system. Exact Host admission defends against arbitrary browser-origin hostnames, and no-store responses reduce HTTP cache retention. Neither control authenticates callers, protects against untrusted local processes, or substitutes for gateway authorization. |
| Retention and deletion | DELETE removes a lead record from the active database. No automatic retention, backup erasure or legal rights-request process is established. Define these before using real data. |
| External services | No marketing, payment, advertising, analytics, AI or public registration workflow is in the declared API scope. Reassess if added. |
| Dependencies and licensing | Review resolved Maven dependencies, transitive licenses and advisories before distribution. No current vulnerability or licensing clearance is claimed. |

For any use involving real contacts, reassess applicable jurisdiction-specific privacy and consumer protection duties with the responsible operator. This document records scope and limitations, not a blanket compliance pass.
