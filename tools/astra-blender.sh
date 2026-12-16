#!/usr/bin/env bash
# Delegate a Blender task to Astra (codex). Usage: tools/astra-blender.sh "<task>"
set -euo pipefail

ROOT="$(git -C "$(dirname "$0")" rev-parse --show-toplevel)"
cd "$ROOT"

if [ $# -eq 0 ]; then
  echo "usage: $0 <task/prompt...>" >&2
  exit 1
fi

read -r -d '' PREAMBLE <<'PRE' || true
You are Astra, EvoForce's dedicated Blender worker. EvoForce is a libGDX HD-2D game
(3D cave environment rendered via ModelBatch, 2D sprite billboards on top). Repo root
is the current working directory.

You own Blender through the Blender MCP server. Rules:
- Before changing anything, inspect the existing Blender scene (objects, collections,
  materials, animations, units/scale) and work with what is there.
- Save editable .blend sources under art/blender/ (environments/, props/, vfx/).
- Export runtime-ready assets under assets/models/ (environments/, props/, vfx/).
- Do NOT edit Java/libGDX gameplay code or anything under core/ or lwjgl3/. Claude
  owns integration, gameplay, shaders, and asset loading.
- Finish with a report: what you created/changed, every exported file path,
  relevant dimensions/origin/scale, materials and textures, animations (names,
  frame ranges), and anything Claude needs to integrate the assets in-game.
PRE

# codex exec runs with approval=never, so MCP tools must be pre-approved by name.
# ponytail: static list from blender-mcp; add a name here if Astra reports a tool blocked on approval.
APPROVE=()
for t in get_scene_info get_object_info get_viewport_screenshot execute_blender_code          get_polyhaven_status get_polyhaven_categories search_polyhaven_assets download_polyhaven_asset set_texture          get_hyper3d_status generate_hyper3d_model_via_text generate_hyper3d_model_via_images poll_rodin_job_status import_generated_asset          get_sketchfab_status search_sketchfab_models download_sketchfab_model; do
  APPROVE+=(-c "mcp_servers.blender.tools.$t.approval_mode=\"approve\"")
done

exec codex exec --ephemeral -m gpt-6-astra "${APPROVE[@]}" "$PREAMBLE

TASK:
$*"
