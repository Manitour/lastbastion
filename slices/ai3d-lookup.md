# AI 3D to Minecraft builds: lookup (2026-12-15)
Status key: V = seen in a primary source, S = secondary or conflicting sources, UNVERIFIED = not checked.

## 1. Text/image-to-3D tools
| Tool | Online/local | Price / free tier | Output | Licence for free-tier output |
|---|---|---|---|---|
| Meshy | online | Free, Pro $20, Premium $40, Ultra $100 per month (S); free credits 100 or 300 (S) | GLB/OBJ etc (UNVERIFIED list); has a blocky/voxel style (S) | CONFLICT: CC BY 4.0 vs personal-only. Read the ToS. |
| Tripo | online | Free about 200-300 credits/month, paid from about $20 (S) | GLB/OBJ (UNVERIFIED) | CONFLICT: Tripo's own blog says CC BY 4.0, a pricing table says non-commercial. |
| Rodin / Hyper3D | online | Pricing inconsistent ($12 vs $30-120 per month) (S); free trial output watermarked (S) | UNVERIFIED | CONFLICT |
| Hunyuan3D 2.1 | local, or HF Space | free | GLB/OBJ | Tencent Hunyuan Community Licence. EU excluded in model-card metadata (V). Check the territory clause. |
| TRELLIS.2 | local only | free | GLB (V) | MIT (V, github.com/microsoft/TRELLIS.2) |
- Local-run tools beat web tools for licence safety: no ToS, no attribution. Web free tiers are murky, so use them for ideas only.
- Sources: https://www.3daistudio.com/3d-generator-ai-comparison-alternatives-guide/ai-3d-generator-pricing-compared , https://www.tripo3d.ai/blog/commercial-use-ai-3d-models , https://github.com/Tencent-Hunyuan/Hunyuan3D-2.1 , https://github.com/microsoft/TRELLIS.2
- Newer tools beyond these: not checked (UNVERIFIED).

## 2. Minecraft-specific AI generators
| Tool | Output | Notes |
|---|---|---|
| BuilderGPT (CyniaAI) | .schem, .mcfunction | Apache-2.0. Development paused. 1.21 not stated (V). Successor: MineClawd (UNVERIFIED). |
| AIbuilder (CurseForge mod) | .litematic via LLM JSON | Needs an API key. Version support UNVERIFIED. |
| Block Dreamer, MC Build Studio | .schem, .litematic, .nbt | Commercial products. Not tested, so quality UNVERIFIED. |
| Construct (Fabric, 1.21.11, Gemini) | schematic data | Wrong loader and version for this pack. |
- LLM text-to-build makes box-and-block shapes (research: arXiv 2406.08751). It is okay for simple houses and is not set-piece quality. No tool found that is proven for NeoForge 1.21.1 Create .nbt (UNVERIFIED).
- Create schematics are plain structure .nbt, so any .nbt output works. Convert .schem or .litematic to .nbt with Litematica or WorldEdit in-game.

## 3. Conversion: ObjToSchematic
- Current: 2.0 web app at objtoschematic.com, with a legacy editor at /legacy. The GitHub repo is 1.0, BSD-3-Clause, desktop last release 0.7.1 (Feb 2023), no more updates (V).
- Inputs: OBJ, GLB, PNG, JPG (V). Exports: .litematic (recommended), .schem, .nbt, .schematic (pre-1.13 IDs, avoid), plus OBJ (V). The web page lists no format detail. Check the 1.21.1 .nbt output yourself.
- Palette: you pick the blocks to include or exclude. Colours are matched from the texture atlas, with dithering and colour-accuracy options. Fallable blocks (sand etc.) can be swapped for solid ones. The web version lists Minecraft 1.13 to 26.4 (V). Free in the browser with no account. Pro adds resource packs, modded blocks and .glb export, at an unknown price. Conversion runs client-side.
- Alternatives: VoxelVision (Blender addon, Litematica export), Litematica or Axiom for paste and fix, Blender remesh followed by manual voxel cleanup.

## 4. This PC (read-only check)
- GPU: AMD Radeon RX 7900 XTX (24 GB VRAM; WMI shows 4 GB because of a 32-bit field). No NVIDIA, so nvidia-smi is absent. Also an AMD iGPU. RAM about 31 GB.
- TRELLIS.2: needs an NVIDIA GPU with 24 GB or more, tested on Linux with CUDA. It will NOT run here as shipped (V).
- Hunyuan3D 2.1: official figures are 10 GB shape, 21 GB texture, 29 GB both (V). Shape-only fits in 24 GB. The official path is CUDA. A community port (VladimirTalyzin/hunyuan3d-2.1-mac-rocm) claims Windows ROCm works, but only verified at low resolution with pure-PyTorch kernels (S). AMD documents a ComfyUI Hunyuan3D 2.1 template, marked for Linux. ROCm on Windows with a 7900 XTX works for ComfyUI per a blog (S). Local use is possible but fiddly. A WSL2 or Linux dual-boot route is likelier to work. Not tested.
- For zero setup, use online tools (see the licence caveat above).

## 5. Quality verdict (my assessment; no solid public examples found)
- Organic set pieces (skulls, statues, trees, rock arches, ruins): GOOD fit. Voxelising a mesh at 40-100 blocks tall hides AI mesh flaws. Expect hand cleanup: palette, floating bits, hollowing, and shading with stairs and slabs. Good use: a 3D reference or a base mesh to sculpt over.
- Architecture (houses, towers): POOR fit. AI meshes give wobbly walls and no interiors, and they voxelise into blobs without Minecraft detailing (windows, rooflines). Hand building, or procedural generation from a scripted schematic, beats it. The LLM text-to-build tools only manage block-simple shapes.
- Best workflow: image or text to GLB (online or local), then Blender cleanup, then ObjToSchematic to .litematic or .nbt, then in-game fix with Axiom or WorldEdit, then export a Create schematic. Credit and licence-check every generated asset.
