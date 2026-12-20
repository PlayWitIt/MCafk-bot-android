// @name Kill Aura
// @description Automatically attacks nearby entities selected by category, with configurable range and rate.
// @version 1.0
// @author AFK Bot
// @enabled false

var cf = mod.settings([
  {key: 'target', tab: 'Targets', type: 'choice',
   options: ['hostile', 'player', 'animal', 'living', 'all'], default: 'hostile',
   label: 'Targets: {v}',
   helps: {
     hostile: 'Attack hostile mobs only.',
     player: 'Attack players only.',
     animal: 'Attack animals and neutral creatures.',
     living: 'Attack hostile mobs and animals.',
     all: 'Attack every living entity category.'
   }},
  {key: 'radius', tab: 'Targets', type: 'slider', min: 2, max: 6, default: 3,
   label: 'Range: {v} blocks'},
  {key: 'ignoreFriends', tab: 'Targets', type: 'toggle', default: true,
   label: 'Ignore friends'},
  {key: 'delay', tab: 'Combat', type: 'slider', min: 100, max: 2000, default: 500,
   label: 'Delay: {v} ms'}
]);

var lastHit = 0;

function isFriend(name) {
  var players = bot.players();
  for (var i = 0; i < players.length; i++) {
    if (players[i].name === name) return players[i].friend;
  }
  return false;
}

function matches(target) {
  if (target.kind === 'player' && cf.target === 'hostile') return false;
  if (target.kind === 'animal' && cf.target === 'hostile') return false;
  if (target.kind === 'hostile' && cf.target === 'player') return false;
  if (target.kind === 'animal' && cf.target === 'player') return false;
  if (target.kind === 'player' && cf.target === 'animal') return false;
  if (target.kind === 'hostile' && cf.target === 'animal') return false;
  if (cf.target === 'living') return target.kind === 'hostile' || target.kind === 'animal';
  if (cf.target === 'all') return true;
  return target.kind === cf.target;
}

mod.on('tick', function () {
  if (!bot.online()) return;
  var now = Date.now();
  if (now - lastHit < cf.delay) return;

  var radius = Math.min(6, cf.radius);
  var targets = world.mobs(radius);
  var picked = null;
  for (var i = 0; i < targets.length; i++) {
    var target = targets[i];
    if (!matches(target)) continue;
    if (cf.ignoreFriends && target.kind === 'player' && isFriend(target.name)) continue;
    if (!picked || target.distance < picked.distance) picked = target;
  }

  if (picked) {
    if (bot.attack(picked, radius)) {
      lastHit = now;
      mod.status([{text: 'Attacking ' + (picked.name || picked.type), color: 'red'}], {screen: true});
    }
  } else {
    mod.status([{text: 'Kill Aura: idle', color: 'gray'}], {screen: true});
  }
});
