--[[
	Voxatile
	Copyright (C) 2026 IGN

	This program is free software: you can redistribute it and/or modify
	it under the terms of the GNU General Public License as published by
	the Free Software Foundation, either version 3 of the License, or
	(at your option) any later version.

	This program is distributed in the hope that it will be useful,
	but WITHOUT ANY WARRANTY; without even the implied warranty of
	MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
	GNU General Public License for more details.

	You should have received a copy of the GNU General Public License
	along with this program.  If not, see <https://www.gnu.org/licenses/>.
]]

function read_json_file(path)
	local file = io.open(path, "r")
	if not file then
		return
	end

	local content = file:read("*all")
	file:close()

	return core.parse_json(content)
end

-- Try to read metadata file voxatile.json
local metadata = read_json_file(core.get_worldpath() .. DIR_DELIM .. "voxatile.json")
if not metadata then
	core.log("error", "Voxatile mod can't read voxatile.json file, aborting")
	return
end

-- Mod global variable
voxatile = {
	metadata = metadata, -- Expose metadata to other mods
}

-- Set player spawn point
if metadata.spawn then
	-- Coordinates from `voxatile.json` file are expressed in Voxatile system (Z is vertical)
	local spawn = {
		x = metadata.spawn.x,
		y = metadata.spawn.z,
		z = metadata.spawn.y,
	}

	local function go_to_spawn(player)
		player:set_pos(spawn)
	end

	core.register_on_respawnplayer(go_to_spawn)
	core.register_on_newplayer(go_to_spawn)
end

-- Remove clouds
core.register_on_joinplayer(function(player)
	-- TODO: use set_clouds() to put height according to a metadata
	player:set_sky({clouds=false})
end)

-- This prevents black areas on already generated world parts
-- (mapgen usually triggers light calculation but there will be no mapgen on blocks we generated)
core.register_on_generated(function(minp, maxp, seed)
	local vm = core.get_mapgen_object("voxelmanip")
	local emin, emax = vm:get_emerged_area()
	vm:set_lighting({day=15, night=0}, emin, emax)
	vm:update_liquids()
	vm:write_to_map()
	vm:update_map()
end)
